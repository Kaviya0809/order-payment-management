package com.example.orderpayment.payments.service;

import com.example.orderpayment.common.api.ConflictException;
import com.example.orderpayment.common.api.DomainErrorCode;
import com.example.orderpayment.common.api.InvalidStateException;
import com.example.orderpayment.common.api.NotFoundException;
import com.example.orderpayment.common.domain.IdempotencyKey;
import com.example.orderpayment.common.repository.IdempotencyKeyRepository;
import com.example.orderpayment.orders.domain.Order;
import com.example.orderpayment.orders.repository.OrderRepository;
import com.example.orderpayment.payments.domain.Payment;
import com.example.orderpayment.payments.domain.PaymentMethod;
import com.example.orderpayment.payments.domain.PaymentStatus;
import com.example.orderpayment.payments.dto.CreatePaymentRequest;
import com.example.orderpayment.payments.dto.PaymentResponse;
import com.example.orderpayment.payments.dto.ProviderCallbackRequest;
import com.example.orderpayment.payments.mapper.PaymentMapper;
import com.example.orderpayment.payments.repository.PaymentRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import reactor.core.publisher.Mono;

@Service
public class PaymentService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneId.of("UTC"));

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PaymentMapper paymentMapper;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            PaymentMapper paymentMapper,
            IdempotencyKeyRepository idempotencyKeyRepository) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.paymentMapper = paymentMapper;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
    }

    public Mono<PaymentResponse> createPayment(
            String orderId, CreatePaymentRequest request, String idempotencyKey) {

        String reqHash = DigestUtils.md5DigestAsHex(request.toString().getBytes());

        Mono<Order> orderMono = orderRepository.findById(orderId)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Order " + orderId + " not found")));

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            return idempotencyKeyRepository.findById(idempotencyKey)
                    .flatMap(existing -> {
                        if (!Objects.equals(existing.getRequestHash(), reqHash)) {
                            return Mono.error(new ConflictException(
                                    DomainErrorCode.IDEMPOTENCY_VIOLATION,
                                    "Idempotency key reused with different request"));
                        }
                        return paymentRepository.findById(existing.getResourceId())
                                .switchIfEmpty(
                                        Mono.error(new NotFoundException("Payment not found")));
                    })
                    .map(paymentMapper::toPaymentResponse)
                    .switchIfEmpty(orderMono.flatMap(order ->
                            actuallyCreatePayment(order, request)
                                    .flatMap(saved ->
                                            idempotencyKeyRepository.save(
                                                            IdempotencyKey.builder()
                                                                    .id(idempotencyKey)
                                                                    .resourceType("PAYMENT")
                                                                    .resourceId(saved.getId())
                                                                    .createdAt(Instant.now())
                                                                    .requestHash(reqHash)
                                                                    .build())
                                                    .thenReturn(saved))
                                    .map(paymentMapper::toPaymentResponse)));
        }

        return orderMono
                .flatMap(order -> actuallyCreatePayment(order, request))
                .map(paymentMapper::toPaymentResponse);
    }

    private Mono<Payment> actuallyCreatePayment(
            Order order, CreatePaymentRequest request) {

        BigDecimal amount =
                request.amount() != null ? request.amount() : order.getGrandTotal();

        Payment payment = paymentMapper.toPayment(request);
        payment.setOrderId(order.getId());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setPaymentRef(generatePaymentRef());
        payment.setAmount(amount);

        return paymentRepository.save(payment)
                .flatMap(saved -> {
                    // Link payment to order
                    order.setPaymentId(saved.getId());
                    return orderRepository.save(order).thenReturn(saved);
                })
                .flatMap(saved -> {
                    // Simulate provider auth for non-COD
                    if (saved.getMethod() == PaymentMethod.COD) {
                        return Mono.just(saved);
                    }
                    // simple "stub" – mark as AUTHORIZED immediately
                    saved.setStatus(PaymentStatus.AUTHORIZED);
                    return paymentRepository.save(saved);
                });
    }

    private String generatePaymentRef() {
        String date = DATE_FMT.format(Instant.now());
        String random = randomAlphaNumeric(7);
        return "PAY-" + date + "-" + random;
    }

    private static String randomAlphaNumeric(int len) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    public Mono<PaymentResponse> getPayment(String id) {
        return paymentRepository.findById(id)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Payment " + id + " not found")))
                .map(paymentMapper::toPaymentResponse);
    }

    public Mono<PaymentResponse> providerCallback(
            String paymentId, ProviderCallbackRequest request) {

        return paymentRepository.findById(paymentId)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Payment " + paymentId + " not found")))
                .flatMap(payment -> {
                    payment.setProviderTxnId(request.providerTxnId());
                    switch (request.outcome()) {
                        case AUTHORIZED -> payment.setStatus(PaymentStatus.AUTHORIZED);
                        case CAPTURED -> payment.setStatus(PaymentStatus.CAPTURED);
                        case FAILED -> {
                            payment.setStatus(PaymentStatus.FAILED);
                            payment.setFailureReason(request.failureReason());
                        }
                    }
                    return paymentRepository.save(payment);
                })
                .map(paymentMapper::toPaymentResponse);
    }

    public Mono<PaymentResponse> capture(String paymentId) {
        return paymentRepository.findById(paymentId)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Payment " + paymentId + " not found")))
                .flatMap(payment -> {
                    if (payment.getStatus() != PaymentStatus.AUTHORIZED) {
                        return Mono.error(new InvalidStateException(
                                "Only AUTHORIZED payments can be captured"));
                    }
                    payment.setStatus(PaymentStatus.CAPTURED);
                    return paymentRepository.save(payment);
                })
                .map(paymentMapper::toPaymentResponse);
    }

    public Mono<PaymentResponse> refund(String paymentId) {
        return paymentRepository.findById(paymentId)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Payment " + paymentId + " not found")))
                .flatMap(payment -> {
                    if (payment.getStatus() != PaymentStatus.CAPTURED) {
                        return Mono.error(new InvalidStateException(
                                "Only CAPTURED payments can be refunded"));
                    }
                    payment.setStatus(PaymentStatus.REFUNDED);
                    return paymentRepository.save(payment);
                })
                .map(paymentMapper::toPaymentResponse);
    }
}
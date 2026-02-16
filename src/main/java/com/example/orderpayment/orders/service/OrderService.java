package com.example.orderpayment.orders.service;

import static com.example.orderpayment.common.util.MoneyUtils.nonNull;
import static com.example.orderpayment.common.util.MoneyUtils.scale;

import com.example.orderpayment.common.api.ConflictException;
import com.example.orderpayment.common.api.DomainErrorCode;
import com.example.orderpayment.common.api.InvalidStateException;
import com.example.orderpayment.common.api.NotFoundException;
import com.example.orderpayment.common.domain.IdempotencyKey;
import com.example.orderpayment.common.repository.IdempotencyKeyRepository;
import com.example.orderpayment.orders.domain.Order;
import com.example.orderpayment.orders.domain.OrderItem;
import com.example.orderpayment.orders.domain.OrderStatus;
import com.example.orderpayment.orders.dto.AddOrderItemRequest;
import com.example.orderpayment.orders.dto.CreateOrderRequest;
import com.example.orderpayment.orders.dto.OrderResponse;
import com.example.orderpayment.orders.dto.UpdateOrderStatusRequest;
import com.example.orderpayment.orders.mapper.OrderMapper;
import com.example.orderpayment.orders.repository.OrderRepository;
import com.example.orderpayment.payments.domain.Payment;
import com.example.orderpayment.payments.domain.PaymentMethod;
import com.example.orderpayment.payments.domain.PaymentStatus;
import com.example.orderpayment.payments.repository.PaymentRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class OrderService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneId.of("UTC"));

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OrderMapper orderMapper;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    public OrderService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            OrderMapper orderMapper,
            IdempotencyKeyRepository idempotencyKeyRepository) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.orderMapper = orderMapper;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
    }

    public Mono<OrderResponse> createOrder(
            CreateOrderRequest request, String idempotencyKey) {

        String requestHash = DigestUtils.md5DigestAsHex(request.toString().getBytes());

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            return idempotencyKeyRepository.findById(idempotencyKey)
                    .flatMap(existing -> {
                        if (!Objects.equals(existing.getRequestHash(), requestHash)) {
                            return Mono.error(new ConflictException(
                                    DomainErrorCode.IDEMPOTENCY_VIOLATION,
                                    "Idempotency key reused with different request"));
                        }
                        return orderRepository.findById(existing.getResourceId())
                                .switchIfEmpty(Mono.error(new NotFoundException("Order not found")));
                    })
                    .map(orderMapper::toOrderResponse)
                    .switchIfEmpty(
                            actuallyCreateOrder(request)
                                    .flatMap(saved ->
                                            idempotencyKeyRepository.save(
                                                            IdempotencyKey.builder()
                                                                    .id(idempotencyKey)
                                                                    .resourceType("ORDER")
                                                                    .resourceId(saved.getId())
                                                                    .createdAt(Instant.now())
                                                                    .requestHash(requestHash)
                                                                    .build())
                                                    .thenReturn(saved))
                                    .map(orderMapper::toOrderResponse));
        }

        return actuallyCreateOrder(request).map(orderMapper::toOrderResponse);
    }

    private Mono<Order> actuallyCreateOrder(CreateOrderRequest request) {
        Order order = orderMapper.toOrder(request);
        order.setOrderNumber(generateOrderNumber());
        order.setStatus(OrderStatus.CREATED);
        computeTotals(order);
        return orderRepository.save(order);
    }

    private String generateOrderNumber() {
        String date = DATE_FMT.format(Instant.now());
        String random = randomAlphaNumeric(7);
        return "ORD-" + date + "-" + random;
    }

    private static String randomAlphaNumeric(int len) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void computeTotals(Order order) {
        BigDecimal subTotal = order.getItems().stream()
                .map(item -> {
                    BigDecimal total = nonNull(item.getUnitPrice())
                            .multiply(BigDecimal.valueOf(item.getQuantity()));
                    total = scale(total);
                    item.setTotal(total);
                    return total;
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal tax = scale(nonNull(order.getTax()));
        BigDecimal shipping = scale(nonNull(order.getShippingFee()));
        BigDecimal grand = scale(subTotal.add(tax).add(shipping));

        order.setSubTotal(scale(subTotal));
        order.setTax(tax);
        order.setShippingFee(shipping);
        order.setGrandTotal(grand);
    }

    public Mono<OrderResponse> getOrder(String id) {
        return orderRepository.findById(id)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Order " + id + " not found")))
                .map(orderMapper::toOrderResponse);
    }

    public Flux<OrderResponse> listOrders(OrderStatus status, int page, int size) {
        if (status != null) {
            return orderRepository.findByStatus(status, page, size)
                    .map(orderMapper::toOrderResponse);
        }

        return orderRepository.findAll()
                .skip((long) page * size)
                .take(size)
                .map(orderMapper::toOrderResponse);
    }

    public Mono<OrderResponse> updateStatus(
            String orderId, UpdateOrderStatusRequest request) {

        return orderRepository.findById(orderId)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Order " + orderId + " not found")))
                .flatMap(order -> validateAndApplyStatus(order, request.newStatus()))
                .flatMap(orderRepository::save)
                .map(orderMapper::toOrderResponse);
    }

    private Mono<Order> validateAndApplyStatus(Order order, OrderStatus newStatus) {
        OrderStatus current = order.getStatus();

        if (current == OrderStatus.DELIVERED || current == OrderStatus.CANCELLED) {
            return Mono.error(
                    new InvalidStateException("Order is already final: " + current));
        }

        if (newStatus == OrderStatus.CANCELLED) {
            order.setStatus(OrderStatus.CANCELLED);
            return Mono.just(order);
        }

        // Allowed transitions
        if (current == OrderStatus.CREATED && newStatus == OrderStatus.CONFIRMED) {
            // Payment coupling: if not COD, must be AUTHORIZED or CAPTURED
            return enforcePaymentForConfirmation(order)
                    .doOnNext(o -> o.setStatus(OrderStatus.CONFIRMED));
        }

        if (current == OrderStatus.CONFIRMED && newStatus == OrderStatus.PACKED
                || current == OrderStatus.PACKED && newStatus == OrderStatus.SHIPPED
                || current == OrderStatus.SHIPPED && newStatus == OrderStatus.DELIVERED) {
            order.setStatus(newStatus);
            return Mono.just(order);
        }

        return Mono.error(
                new InvalidStateException(
                        "Invalid transition " + current + " -> " + newStatus));
    }

    private Mono<Order> enforcePaymentForConfirmation(Order order) {
        // COD allowed to confirm without payment
        // if paymentMethod is COD we don't need payment
        // We stored paymentMethod in Payment, not directly in Order – check payment if exists
        if (order.getPaymentId() == null) {
            // Assume COD if no payment yet: as per spec, order can be confirmed if COD
            return Mono.just(order);
        }
        return paymentRepository.findById(order.getPaymentId())
                .switchIfEmpty(
                        Mono.error(new InvalidStateException("Payment not found for order")))
                .flatMap(payment -> {
                    if (payment.getMethod() == PaymentMethod.COD) {
                        return Mono.just(order);
                    }
                    if (payment.getStatus() == PaymentStatus.AUTHORIZED
                            || payment.getStatus() == PaymentStatus.CAPTURED) {
                        return Mono.just(order);
                    }
                    return Mono.error(
                            new InvalidStateException(
                                    "Payment status " + payment.getStatus()
                                            + " does not allow order confirmation"));
                });
    }

    public Mono<OrderResponse> addItem(String orderId, AddOrderItemRequest request) {
        return orderRepository.findById(orderId)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Order " + orderId + " not found")))
                .flatMap(order -> {
                    if (!isEditable(order)) {
                        return Mono.error(
                                new ConflictException(
                                        DomainErrorCode.CONFLICT,
                                        "Order not editable in status " + order.getStatus()));
                    }
                    List<OrderItem> items =
                            order.getItems() != null ? new ArrayList<>(order.getItems()) : new ArrayList<>();
                    OrderItem newItem =
                            OrderItem.builder()
                                    .id(UUID.randomUUID().toString())
                                    .productId(request.productId())
                                    .name(request.name())
                                    .unitPrice(scale(request.unitPrice()))
                                    .quantity(request.quantity())
                                    .build();
                    items.add(newItem);
                    order.setItems(items);
                    computeTotals(order);
                    return orderRepository.save(order);
                })
                .map(orderMapper::toOrderResponse);
    }

    public Mono<OrderResponse> removeItem(String orderId, String itemId) {
        return orderRepository.findById(orderId)
                .switchIfEmpty(
                        Mono.error(new NotFoundException("Order " + orderId + " not found")))
                .flatMap(order -> {
                    if (!isEditable(order)) {
                        return Mono.error(
                                new ConflictException(
                                        DomainErrorCode.CONFLICT,
                                        "Order not editable in status " + order.getStatus()));
                    }
                    if (order.getItems() == null
                            || order.getItems().stream().noneMatch(i -> i.getId().equals(itemId))) {
                        return Mono.error(
                                new NotFoundException("Order item " + itemId + " not found"));
                    }
                    order.getItems().removeIf(i -> i.getId().equals(itemId));
                    computeTotals(order);
                    return orderRepository.save(order);
                })
                .map(orderMapper::toOrderResponse);
    }

    private boolean isEditable(Order order) {
        return order.getStatus() == OrderStatus.CREATED
                || order.getStatus() == OrderStatus.CONFIRMED
                || order.getStatus() == OrderStatus.PACKED;
    }
}
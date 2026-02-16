package com.example.orderpayment.payments.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.orderpayment.common.repository.IdempotencyKeyRepository;
import com.example.orderpayment.orders.repository.OrderRepository;
import com.example.orderpayment.payments.domain.Payment;
import com.example.orderpayment.payments.domain.PaymentMethod;
import com.example.orderpayment.payments.domain.PaymentStatus;
import com.example.orderpayment.payments.mapper.PaymentMapper;
import com.example.orderpayment.payments.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private IdempotencyKeyRepository idempotencyRepo;

    private PaymentMapper paymentMapper = Mappers.getMapper(PaymentMapper.class);

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        paymentService = new PaymentService(paymentRepository, orderRepository,
                paymentMapper, idempotencyRepo);
    }

    @Test
    void captureOnlyAuthorized() {
        Payment p = Payment.builder()
                .id("pay1")
                .status(PaymentStatus.AUTHORIZED)
                .method(PaymentMethod.CARD)
                .build();
        when(paymentRepository.findById("pay1")).thenReturn(Mono.just(p));
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(i -> Mono.just(i.getArgument(0)));

        StepVerifier.create(paymentService.capture("pay1"))
                .assertNext(resp ->
                        org.assertj.core.api.Assertions.assertThat(resp.status())
                                .isEqualTo(PaymentStatus.CAPTURED))
                .verifyComplete();
    }
}
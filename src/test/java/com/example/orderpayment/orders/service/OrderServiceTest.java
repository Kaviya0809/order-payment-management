package com.example.orderpayment.orders.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.orderpayment.common.repository.IdempotencyKeyRepository;
import com.example.orderpayment.orders.domain.Order;
import com.example.orderpayment.orders.domain.OrderStatus;
import com.example.orderpayment.orders.dto.CreateOrderRequest;
import com.example.orderpayment.orders.mapper.OrderMapper;
import com.example.orderpayment.orders.repository.OrderRepository;
import com.example.orderpayment.payments.repository.PaymentRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private IdempotencyKeyRepository idempotencyRepo;

    private OrderMapper orderMapper = Mappers.getMapper(OrderMapper.class);

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        orderService = new OrderService(orderRepository, paymentRepository, orderMapper, idempotencyRepo);
    }

    @Test
    void createOrderComputesTotals() {
        CreateOrderRequest.CreateOrderItem item =
                new CreateOrderRequest.CreateOrderItem("p1", "Product 1",
                        new BigDecimal("100.00"), 2);
        CreateOrderRequest req =
                new CreateOrderRequest("cust1", "INR", List.of(item),
                        new BigDecimal("10.00"), new BigDecimal("20.00"), null);

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> {
                    Order o = invocation.getArgument(0);
                    o.setId("id1");
                    return Mono.just(o);
                });

        StepVerifier.create(orderService.createOrder(req, null))
                .assertNext(resp -> {
                    // subtotal = 100*2 = 200
                    // grand = 200 + 10 + 20 = 230
                    org.assertj.core.api.Assertions.assertThat(resp.subTotal())
                            .isEqualByComparingTo("200.00");
                    org.assertj.core.api.Assertions.assertThat(resp.grandTotal())
                            .isEqualByComparingTo("230.00");
                    org.assertj.core.api.Assertions.assertThat(resp.status())
                            .isEqualTo(OrderStatus.CREATED);
                })
                .verifyComplete();
    }
}
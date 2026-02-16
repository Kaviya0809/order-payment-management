package com.example.orderpayment;

import com.example.orderpayment.orders.domain.OrderStatus;
import com.example.orderpayment.orders.dto.CreateOrderRequest;
import com.example.orderpayment.orders.dto.CreateOrderRequest.CreateOrderItem;
import com.example.orderpayment.orders.dto.OrderResponse;
import com.example.orderpayment.orders.dto.UpdateOrderStatusRequest;
import com.example.orderpayment.payments.domain.PaymentMethod;
import com.example.orderpayment.payments.dto.CreatePaymentRequest;
import com.example.orderpayment.payments.dto.PaymentResponse;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.reactive.server.WebTestClient;

@ExtendWith(SpringExtension.class)
@SpringBootTest
@AutoConfigureWebTestClient
class IntegrationFlowTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void flow1_CreateOrder_Payment_Authorize_Capture_Confirm_Ship_Deliver() {
        // 1. Create order
        CreateOrderItem item =
                new CreateOrderItem(
                        "p1",
                        "Product 1",
                        new BigDecimal("100.00"),
                        2);

        CreateOrderRequest orderReq =
                new CreateOrderRequest(
                        "cust1",
                        "INR",
                        List.of(item),
                        new BigDecimal("10.00"),
                        new BigDecimal("20.00"),
                        PaymentMethod.CARD);

        OrderResponse order = webTestClient.post()
                .uri("/api/v1/orders")
                .bodyValue(orderReq)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();

        // 2. Create payment
        CreatePaymentRequest payReq =
                new CreatePaymentRequest(PaymentMethod.CARD, "INR", null);

        PaymentResponse payment = webTestClient.post()
                .uri("/api/v1/orders/{id}/payments", order.id())
                .bodyValue(payReq)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(PaymentResponse.class)
                .returnResult()
                .getResponseBody();

        // 3. Capture
        payment = webTestClient.post()
                .uri("/api/v1/payments/{id}/capture", payment.id())
                .exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody(PaymentResponse.class)
                .returnResult()
                .getResponseBody();

        // 4. Confirm order
        order = webTestClient.patch()
                .uri("/api/v1/orders/{id}/status", order.id())
                .bodyValue(new UpdateOrderStatusRequest(
                        OrderStatus.CONFIRMED, "ok"))
                .exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();

        // 5. Pack, ship, deliver
        order = webTestClient.patch()
                .uri("/api/v1/orders/{id}/status", order.id())
                .bodyValue(new UpdateOrderStatusRequest(
                        OrderStatus.PACKED, null))
                .exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();

        order = webTestClient.patch()
                .uri("/api/v1/orders/{id}/status", order.id())
                .bodyValue(new UpdateOrderStatusRequest(
                        OrderStatus.SHIPPED, null))
                .exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();

        order = webTestClient.patch()
                .uri("/api/v1/orders/{id}/status", order.id())
                .bodyValue(new UpdateOrderStatusRequest(
                        OrderStatus.DELIVERED, null))
                .exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();
    }
}
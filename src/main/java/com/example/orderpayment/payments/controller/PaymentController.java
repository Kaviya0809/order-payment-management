package com.example.orderpayment.payments.controller;

import com.example.orderpayment.payments.dto.CreatePaymentRequest;
import com.example.orderpayment.payments.dto.PaymentResponse;
import com.example.orderpayment.payments.dto.ProviderCallbackRequest;
import com.example.orderpayment.payments.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Tag(name = "Payments", description = "Payment lifecycle APIs")
@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(summary = "Create a payment for an order")
    @PostMapping("/api/v1/orders/{orderId}/payments")
    public Mono<ResponseEntity<PaymentResponse>> createPayment(
            @PathVariable("orderId") String orderId,
            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,
            @Valid @RequestBody CreatePaymentRequest request,
            ServerHttpRequest httpRequest) {

        return paymentService.createPayment(orderId, request, idempotencyKey)
                .map(resp -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .header("Location",
                                httpRequest.getPath().value() + "/" + resp.id())
                        .body(resp));
    }

    @Operation(summary = "Get payment by id")
    @GetMapping("/api/v1/payments/{id}")
    public Mono<ResponseEntity<PaymentResponse>> getPayment(
            @PathVariable("id") String id) {
        return paymentService.getPayment(id).map(ResponseEntity::ok);
    }

    @Operation(summary = "Provider callback (simulate gateway webhooks)")
    @PostMapping("/api/v1/payments/{paymentId}/provider-callback")
    public Mono<PaymentResponse> providerCallback(
            @PathVariable("paymentId") String paymentId,
            @Valid @RequestBody ProviderCallbackRequest request) {
        return paymentService.providerCallback(paymentId, request);
    }

    @Operation(summary = "Capture an authorized payment")
    @PostMapping("/api/v1/payments/{paymentId}/capture")
    public Mono<PaymentResponse> capture(
            @PathVariable("paymentId") String paymentId) {
        return paymentService.capture(paymentId);
    }

    @Operation(summary = "Refund a captured payment")
    @PostMapping("/api/v1/payments/{paymentId}/refund")
    public Mono<PaymentResponse> refund(
            @PathVariable("paymentId") String paymentId) {
        return paymentService.refund(paymentId);
    }
}
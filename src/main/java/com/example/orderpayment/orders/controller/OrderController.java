package com.example.orderpayment.orders.controller;

import com.example.orderpayment.orders.domain.OrderStatus;
import com.example.orderpayment.orders.dto.AddOrderItemRequest;
import com.example.orderpayment.orders.dto.CreateOrderRequest;
import com.example.orderpayment.orders.dto.OrderResponse;
import com.example.orderpayment.orders.dto.UpdateOrderStatusRequest;
import com.example.orderpayment.orders.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Tag(name = "Orders", description = "Order lifecycle APIs")
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(summary = "Create order")
    @PostMapping
    public Mono<ResponseEntity<OrderResponse>> createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request,
            ServerHttpRequest httpRequest) {

        return orderService.createOrder(request, idempotencyKey)
                .map(resp -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .header("Location",
                                httpRequest.getPath().value() + "/" + resp.id())
                        .body(resp));
    }

    @Operation(summary = "Get order by id")
    @GetMapping("/{id}")
    public Mono<ResponseEntity<OrderResponse>> getOrder(
            @PathVariable("id") String id) {
        return orderService.getOrder(id).map(ResponseEntity::ok);
    }

    @Operation(summary = "List orders")
    @GetMapping
    public Flux<OrderResponse> listOrders(
            @RequestParam(value = "status", required = false) OrderStatus status,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        return orderService.listOrders(status, page, size);
    }

    @Operation(summary = "Update order status")
    @PatchMapping("/{id}/status")
    public Mono<OrderResponse> updateStatus(
            @PathVariable("id") String id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        return orderService.updateStatus(id, request);
    }

    @Operation(summary = "Add order item")
    @PostMapping("/{id}/items")
    public Mono<OrderResponse> addItem(
            @PathVariable("id") String id,
            @Valid @RequestBody AddOrderItemRequest request) {
        return orderService.addItem(id, request);
    }

    @Operation(summary = "Delete order item")
    @DeleteMapping("/{id}/items/{itemId}")
    public Mono<OrderResponse> deleteItem(
            @PathVariable("id") String id,
            @PathVariable("itemId") String itemId) {
        return orderService.removeItem(id, itemId);
    }
}
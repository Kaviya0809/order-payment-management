package com.example.orderpayment.orders.dto;

import com.example.orderpayment.orders.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        String id,
        String orderNumber,
        String customerId,
        String currency,
        BigDecimal subTotal,
        BigDecimal tax,
        BigDecimal shippingFee,
        BigDecimal grandTotal,
        OrderStatus status,
        String paymentId,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public record OrderItemResponse(
            String id,
            String productId,
            String name,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal total
    ) {}
}
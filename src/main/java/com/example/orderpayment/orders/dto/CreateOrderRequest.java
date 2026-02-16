package com.example.orderpayment.orders.dto;

import com.example.orderpayment.payments.domain.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.math.BigDecimal;
import java.util.List;

public record CreateOrderRequest(
        String customerId,
        @NotBlank String currency,
        @NotEmpty List<@Valid CreateOrderItem> items,
        @DecimalMin("0.00") BigDecimal tax,
        @DecimalMin("0.00") BigDecimal shippingFee,
        PaymentMethod paymentMethod
) {
    public record CreateOrderItem(
            @NotBlank String productId,
            @NotBlank String name,
            @DecimalMin("0.00") BigDecimal unitPrice,
            int quantity
    ) {}
}
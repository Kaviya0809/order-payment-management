package com.example.orderpayment.orders.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record AddOrderItemRequest(
        @NotBlank String productId,
        @NotBlank String name,
        @DecimalMin("0.00") BigDecimal unitPrice,
        @Min(1) int quantity
) {}
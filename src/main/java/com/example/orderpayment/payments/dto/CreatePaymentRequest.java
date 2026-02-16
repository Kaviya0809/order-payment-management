package com.example.orderpayment.payments.dto;

import com.example.orderpayment.payments.domain.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CreatePaymentRequest(
        @NotNull PaymentMethod method,
        @NotBlank String currency,
        @DecimalMin("0.00") BigDecimal amount
) {}
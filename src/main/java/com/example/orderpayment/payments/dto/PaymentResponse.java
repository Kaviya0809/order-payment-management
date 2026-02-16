package com.example.orderpayment.payments.dto;

import com.example.orderpayment.payments.domain.PaymentMethod;
import com.example.orderpayment.payments.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        String id,
        String paymentRef,
        String orderId,
        PaymentStatus status,
        PaymentMethod method,
        BigDecimal amount,
        String currency,
        String providerTxnId,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) {}
package com.example.orderpayment.payments.domain;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    private String id;

    private String paymentRef;

    private String orderId;

    private BigDecimal amount;

    private String currency;

    private PaymentMethod method;

    private PaymentStatus status;

    private String providerTxnId;

    private String failureReason;

    private Instant createdAt;

    private Instant updatedAt;
}
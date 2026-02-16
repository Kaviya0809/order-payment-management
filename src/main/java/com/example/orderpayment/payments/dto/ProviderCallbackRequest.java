package com.example.orderpayment.payments.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProviderCallbackRequest(
        @NotBlank String providerTxnId,
        @NotNull Outcome outcome,
        String failureReason
) {
    public enum Outcome {
        AUTHORIZED,
        CAPTURED,
        FAILED
    }
}
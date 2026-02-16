package com.example.orderpayment.common.api;

public enum DomainErrorCode {
    VALIDATION_ERROR,
    NOT_FOUND,
    DUPLICATE,
    CONFLICT,
    INVALID_STATE,
    IDEMPOTENCY_VIOLATION,
    PROVIDER_ERROR,
    VIOLATION_ERROR
}
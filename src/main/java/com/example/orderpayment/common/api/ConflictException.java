package com.example.orderpayment.common.api;

public class ConflictException extends RuntimeException {
    private final DomainErrorCode code;

    public ConflictException(DomainErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public DomainErrorCode getCode() {
        return code;
    }
}
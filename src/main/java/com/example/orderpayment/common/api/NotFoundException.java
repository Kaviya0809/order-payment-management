package com.example.orderpayment.common.api;

public class NotFoundException extends RuntimeException {
    private final DomainErrorCode code;

    public NotFoundException(String message) {
        this(DomainErrorCode.NOT_FOUND, message);
    }

    public NotFoundException(DomainErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public DomainErrorCode getCode() {
        return code;
    }
}
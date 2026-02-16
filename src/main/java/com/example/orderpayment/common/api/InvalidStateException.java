package com.example.orderpayment.common.api;

public class InvalidStateException extends RuntimeException {
    private final DomainErrorCode code;

    public InvalidStateException(String message) {
        this(DomainErrorCode.INVALID_STATE, message);
    }

    public InvalidStateException(DomainErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public DomainErrorCode getCode() {
        return code;
    }
}
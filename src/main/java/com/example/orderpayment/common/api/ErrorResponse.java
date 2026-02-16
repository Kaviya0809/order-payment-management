package com.example.orderpayment.common.api;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        String path,
        DomainErrorCode errorCode,
        String message,
        Map<String, Object> details
) {}
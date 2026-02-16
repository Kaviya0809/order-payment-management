package com.example.orderpayment.common.domain;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IdempotencyKey {

    private String id; // the key

    private String resourceType; // ORDER, PAYMENT

    private String resourceId;

    private Instant createdAt;

    // Optional: hash of request body to detect shape mismatch
    private String requestHash;
}
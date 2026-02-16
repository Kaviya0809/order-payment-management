package com.example.orderpayment.orders.dto;

import com.example.orderpayment.orders.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull OrderStatus newStatus,
        String reason
) {}
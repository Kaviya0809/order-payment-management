package com.example.orderpayment.orders.domain;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem {
    private String id; // random UUID
    private String productId;
    private String name;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal total;
}
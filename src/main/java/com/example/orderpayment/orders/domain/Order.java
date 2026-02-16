package com.example.orderpayment.orders.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    private String id;

    private String orderNumber;

    private String customerId;

    private List<OrderItem> items;

    private String currency;

    private BigDecimal subTotal;

    private BigDecimal tax;

    private BigDecimal shippingFee;

    private BigDecimal grandTotal;

    private OrderStatus status;

    private String paymentId;

    private Map<String, Object> metadata;

    private Instant createdAt;

    private Instant updatedAt;
}
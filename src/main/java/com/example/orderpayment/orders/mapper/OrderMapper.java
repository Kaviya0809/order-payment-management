package com.example.orderpayment.orders.mapper;

import com.example.orderpayment.orders.domain.Order;
import com.example.orderpayment.orders.domain.OrderItem;
import com.example.orderpayment.orders.dto.CreateOrderRequest;
import com.example.orderpayment.orders.dto.OrderResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface OrderMapper {

    @Mapping(target = "id", ignore = true)              // generated in repository
    @Mapping(target = "orderNumber", ignore = true)     // generated in service
    @Mapping(target = "subTotal", ignore = true)        // computed in service
    @Mapping(target = "tax", source = "tax")
    @Mapping(target = "shippingFee", source = "shippingFee")
    @Mapping(target = "grandTotal", ignore = true)      // computed in service
    @Mapping(target = "status", ignore = true)          // set in service
    @Mapping(target = "paymentId", ignore = true)
    @Mapping(target = "metadata", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Order toOrder(CreateOrderRequest request);

    // Map each request item to OrderItem, ignoring id and total
    @Mapping(target = "id", ignore = true)              // generated when adding items
    @Mapping(target = "total", ignore = true)           // computed in computeTotals
    OrderItem toOrderItem(CreateOrderRequest.CreateOrderItem requestItem);

    OrderResponse toOrderResponse(Order order);
}
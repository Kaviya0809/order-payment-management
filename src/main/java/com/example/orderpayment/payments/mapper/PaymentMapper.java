package com.example.orderpayment.payments.mapper;

import com.example.orderpayment.payments.domain.Payment;
import com.example.orderpayment.payments.dto.CreatePaymentRequest;
import com.example.orderpayment.payments.dto.PaymentResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "paymentRef", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "orderId", ignore = true)
    @Mapping(target = "providerTxnId", ignore = true)
    @Mapping(target = "failureReason", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Payment toPayment(CreatePaymentRequest request);

    PaymentResponse toPaymentResponse(Payment payment);
}
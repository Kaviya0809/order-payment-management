package com.example.orderpayment.payments.repository;

import com.example.orderpayment.payments.domain.Payment;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PaymentRepository {

    <S extends Payment> Mono<S> save(S entity);

    Mono<Payment> findById(String id);

    Flux<Payment> findAll();

    Mono<Void> deleteAll();
}
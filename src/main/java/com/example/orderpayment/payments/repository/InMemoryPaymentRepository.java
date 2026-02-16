package com.example.orderpayment.payments.repository;

import com.example.orderpayment.payments.domain.Payment;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class InMemoryPaymentRepository implements PaymentRepository {

    private final Map<String, Payment> store = new ConcurrentHashMap<>();

    @Override
    public <S extends Payment> Mono<S> save(S entity) {
        if (entity.getId() == null) {
            entity.setId(UUID.randomUUID().toString());
        }
        store.put(entity.getId(), entity);
        return Mono.just(entity);
    }

    @Override
    public Mono<Payment> findById(String id) {
        Payment p = store.get(id);
        return p == null ? Mono.empty() : Mono.just(p);
    }

    @Override
    public Flux<Payment> findAll() {
        return Flux.fromIterable(store.values());
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
        return Mono.empty();
    }
}
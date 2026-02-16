package com.example.orderpayment.common.repository;

import com.example.orderpayment.common.domain.IdempotencyKey;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface IdempotencyKeyRepository {

    <S extends IdempotencyKey> Mono<S> save(S entity);

    Mono<IdempotencyKey> findById(String id);

    Flux<IdempotencyKey> findAll();

    Mono<Void> deleteAll();
}
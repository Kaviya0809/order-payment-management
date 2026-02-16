package com.example.orderpayment.common.repository;

import com.example.orderpayment.common.domain.IdempotencyKey;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class InMemoryIdempotencyKeyRepository implements IdempotencyKeyRepository {

    private final Map<String, IdempotencyKey> store = new ConcurrentHashMap<>();

    @Override
    public <S extends IdempotencyKey> Mono<S> save(S entity) {
        if (entity.getId() == null) {
            entity.setId(UUID.randomUUID().toString());
        }
        store.put(entity.getId(), entity);
        return Mono.just(entity);
    }

    @Override
    public Mono<IdempotencyKey> findById(String id) {
        IdempotencyKey key = store.get(id);
        return key == null ? Mono.empty() : Mono.just(key);
    }

    @Override
    public Flux<IdempotencyKey> findAll() {
        return Flux.fromIterable(store.values());
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
        return Mono.empty();
    }
}
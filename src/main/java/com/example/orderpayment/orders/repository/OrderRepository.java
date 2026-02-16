package com.example.orderpayment.orders.repository;

import com.example.orderpayment.orders.domain.Order;
import com.example.orderpayment.orders.domain.OrderStatus;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface OrderRepository {

    <S extends Order> Mono<S> save(S entity);

    Mono<Order> findById(String id);

    Flux<Order> findAll();

    Mono<Void> deleteAll();

    // Simple pagination: page + size instead of Pageable
    Flux<Order> findByStatus(OrderStatus status, int page, int size);
}
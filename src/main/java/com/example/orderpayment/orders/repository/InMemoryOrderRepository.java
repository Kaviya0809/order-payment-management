package com.example.orderpayment.orders.repository;

import com.example.orderpayment.orders.domain.Order;
import com.example.orderpayment.orders.domain.OrderStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class InMemoryOrderRepository implements OrderRepository {

    private final Map<String, Order> store = new ConcurrentHashMap<>();

    @Override
    public <S extends Order> Mono<S> save(S entity) {
        if (entity.getId() == null) {
            entity.setId(UUID.randomUUID().toString());
        }
        store.put(entity.getId(), entity);
        return Mono.just(entity);
    }

    @Override
    public Mono<Order> findById(String id) {
        Order o = store.get(id);
        return o == null ? Mono.empty() : Mono.just(o);
    }

    @Override
    public Flux<Order> findAll() {
        return Flux.fromIterable(store.values());
    }

    @Override
    public Mono<Void> deleteAll() {
        store.clear();
        return Mono.empty();
    }

    @Override
    public Flux<Order> findByStatus(OrderStatus status, int page, int size) {
        List<Order> filtered = new ArrayList<>();
        for (Order o : store.values()) {
            if (o.getStatus() == status) {
                filtered.add(o);
            }
        }

        int from = page * size;
        int to = Math.min(from + size, filtered.size());
        if (from >= filtered.size()) {
            return Flux.empty();
        }
        return Flux.fromIterable(filtered.subList(from, to));
    }
}
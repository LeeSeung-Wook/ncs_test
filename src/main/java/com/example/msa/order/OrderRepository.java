package com.example.msa.order;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class OrderRepository {
    private final AtomicInteger sequence = new AtomicInteger(1);
    private final Map<Integer, Order> orders = new ConcurrentHashMap<>();

    public Order create(int productId, int quantity) {
        Order order = new Order(sequence.getAndIncrement(), productId, quantity);
        orders.put(order.id(), order);
        return order;
    }

    public Optional<Order> findById(int id) {
        return Optional.ofNullable(orders.get(id));
    }

    public List<Order> findAll() {
        return new ArrayList<>(orders.values());
    }
}

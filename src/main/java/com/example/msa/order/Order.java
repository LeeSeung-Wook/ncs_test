package com.example.msa.order;

import com.example.msa.common.Json;

import java.time.LocalDateTime;

public class Order {
    private final int id;
    private final int productId;
    private final int quantity;
    private final LocalDateTime createdAt;
    private OrderStatus status;
    private String message;

    public Order(int id, int productId, int quantity) {
        this.id = id;
        this.productId = productId;
        this.quantity = quantity;
        this.createdAt = LocalDateTime.now();
        this.status = OrderStatus.PENDING;
        this.message = "주문 처리 대기";
    }

    public int id() {
        return id;
    }

    public synchronized void complete() {
        this.status = OrderStatus.COMPLETED;
        this.message = "구매가 완료되었습니다.";
    }

    public synchronized void fail(String message) {
        this.status = OrderStatus.FAILED;
        this.message = message;
    }

    public synchronized String toJson() {
        return "{"
                + "\"id\":" + id + ","
                + "\"productId\":" + productId + ","
                + "\"quantity\":" + quantity + ","
                + "\"status\":" + Json.quote(status.name()) + ","
                + "\"message\":" + Json.quote(message) + ","
                + "\"createdAt\":" + Json.quote(createdAt.toString())
                + "}";
    }
}

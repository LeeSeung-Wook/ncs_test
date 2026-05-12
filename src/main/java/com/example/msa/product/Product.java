package com.example.msa.product;

import com.example.msa.common.Json;

public class Product {
    private final int id;
    private final String name;
    private int stock;

    public Product(int id, String name, int stock) {
        this.id = id;
        this.name = name;
        this.stock = stock;
    }

    public synchronized boolean decreaseStock(int quantity) {
        validateQuantity(quantity);
        if (stock < quantity) {
            return false;
        }
        stock -= quantity;
        return true;
    }

    public synchronized void increaseStock(int quantity) {
        validateQuantity(quantity);
        stock += quantity;
    }

    public synchronized void setStock(int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("재고는 0개 이상이어야 합니다.");
        }
        this.stock = stock;
    }

    public synchronized int stock() {
        return stock;
    }

    public synchronized String toJson() {
        return "{"
                + "\"id\":" + id + ","
                + "\"name\":" + Json.quote(name) + ","
                + "\"stock\":" + stock
                + "}";
    }

    private void validateQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("수량은 1개 이상이어야 합니다.");
        }
    }
}

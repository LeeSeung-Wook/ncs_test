package com.example.msa.product;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ProductRepository {
    private final Map<Integer, Product> products = new ConcurrentHashMap<>();

    public ProductRepository() {
        products.put(1, new Product(1, "Laptop", 10));
        products.put(2, new Product(2, "Keyboard", 5));
        products.put(3, new Product(3, "Mouse", 0));
    }

    public List<Product> findAll() {
        return new ArrayList<>(products.values());
    }

    public Optional<Product> findById(int id) {
        return Optional.ofNullable(products.get(id));
    }
}

package com.example.msa.order;

public record ProductClientResult(boolean success, String message) {
    public static ProductClientResult success(String message) {
        return new ProductClientResult(true, message);
    }

    public static ProductClientResult failure(String message) {
        return new ProductClientResult(false, message);
    }
}

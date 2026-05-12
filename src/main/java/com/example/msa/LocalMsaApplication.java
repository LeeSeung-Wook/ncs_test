package com.example.msa;

import com.example.msa.order.OrderService;
import com.example.msa.product.ProductService;

public class LocalMsaApplication {
    public static void main(String[] args) throws Exception {
        ProductService productService = new ProductService(8085);
        OrderService orderService = new OrderService(8086, "http://localhost:8085");

        productService.start();
        orderService.start();

        System.out.println("Product Service: http://localhost:8085");
        System.out.println("Order Service:   http://localhost:8086");
        System.out.println("Press Ctrl+C to stop.");
        Thread.currentThread().join();
    }
}

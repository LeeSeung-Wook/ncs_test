package com.example.msa.test;

import com.example.msa.order.OrderService;
import com.example.msa.product.ProductService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class IntegrationTest {
    private static final int PRODUCT_PORT = 18081;
    private static final int ORDER_PORT = 18082;
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        ProductService productService = new ProductService(PRODUCT_PORT);
        OrderService orderService = new OrderService(ORDER_PORT, "http://localhost:" + PRODUCT_PORT);

        productService.start();
        orderService.start();

        try {
            testSuccessfulOrder();
            testOutOfStockOrder();
            testCompensationTransaction();
            System.out.println("ALL TESTS PASSED");
        } finally {
            orderService.stop();
            productService.stop();
        }
    }

    private static void testSuccessfulOrder() throws Exception {
        post("http://localhost:" + PRODUCT_PORT + "/products/1/stock", "{\"stock\":10}");

        Response order = post("http://localhost:" + ORDER_PORT + "/orders", "{\"productId\":1,\"quantity\":3}");
        assertStatus(order, 201);
        assertContains(order.body(), "\"status\":\"COMPLETED\"");

        Response product = get("http://localhost:" + PRODUCT_PORT + "/products/1");
        assertContains(product.body(), "\"stock\":7");
    }

    private static void testOutOfStockOrder() throws Exception {
        post("http://localhost:" + PRODUCT_PORT + "/products/2/stock", "{\"stock\":1}");

        Response order = post("http://localhost:" + ORDER_PORT + "/orders", "{\"productId\":2,\"quantity\":5}");
        assertStatus(order, 409);
        assertContains(order.body(), "\"status\":\"FAILED\"");

        Response product = get("http://localhost:" + PRODUCT_PORT + "/products/2");
        assertContains(product.body(), "\"stock\":1");

        Response notifications = get("http://localhost:" + ORDER_PORT + "/notifications");
        assertContains(notifications.body(), "재고 감소 실패");
    }

    private static void testCompensationTransaction() throws Exception {
        post("http://localhost:" + PRODUCT_PORT + "/products/1/stock", "{\"stock\":4}");

        Response order = post(
                "http://localhost:" + ORDER_PORT + "/orders",
                "{\"productId\":1,\"quantity\":2,\"simulateFailureAfterStockDecrease\":true}"
        );
        assertStatus(order, 500);
        assertContains(order.body(), "\"status\":\"FAILED\"");
        assertContains(order.body(), "보상 트랜잭션");

        Response product = get("http://localhost:" + PRODUCT_PORT + "/products/1");
        assertContains(product.body(), "\"stock\":4");
    }

    private static Response get(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body());
    }

    private static Response post(String url, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body());
    }

    private static void assertStatus(Response response, int expectedStatus) {
        if (response.statusCode() != expectedStatus) {
            throw new AssertionError("Expected status " + expectedStatus + " but was " + response.statusCode()
                    + ". Body=" + response.body());
        }
    }

    private static void assertContains(String text, String expected) {
        if (!text.contains(expected)) {
            throw new AssertionError("Expected body to contain [" + expected + "] but was: " + text);
        }
    }

    private record Response(int statusCode, String body) {
    }
}

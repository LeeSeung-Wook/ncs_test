package com.example.msa.order;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ProductClient {
    private final String baseUrl;
    private final HttpClient httpClient;

    public ProductClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public ProductClientResult decreaseStock(int productId, int quantity) {
        return postStockCommand(productId, quantity, "decrease-stock");
    }

    public ProductClientResult increaseStock(int productId, int quantity) {
        return postStockCommand(productId, quantity, "increase-stock");
    }

    private ProductClientResult postStockCommand(int productId, int quantity, String command) {
        String body = "{\"quantity\":" + quantity + "}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/products/" + productId + "/" + command))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return ProductClientResult.success(response.body());
            }
            return ProductClientResult.failure("Product Service 응답 실패(status=" + response.statusCode() + "): " + response.body());
        } catch (IOException exception) {
            return ProductClientResult.failure("Product Service 호출 실패: " + exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return ProductClientResult.failure("Product Service 호출이 중단되었습니다.");
        }
    }
}

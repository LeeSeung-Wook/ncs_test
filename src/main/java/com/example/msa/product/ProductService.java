package com.example.msa.product;

import com.example.msa.common.HttpSupport;
import com.example.msa.common.Json;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.stream.Collectors;

public class ProductService {
    private final int port;
    private final ProductRepository repository;
    private HttpServer server;

    public ProductService(int port) {
        this.port = port;
        this.repository = new ProductRepository();
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/products", this::handleProducts);
        server.setExecutor(null);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handleProducts(HttpExchange exchange) throws IOException {
        try {
            String[] parts = HttpSupport.pathParts(exchange);

            if (parts.length == 1 && "GET".equals(exchange.getRequestMethod())) {
                String body = repository.findAll().stream()
                        .map(Product::toJson)
                        .collect(Collectors.joining(",", "[", "]"));
                HttpSupport.sendJson(exchange, 200, body);
                return;
            }

            if (parts.length == 2 && "GET".equals(exchange.getRequestMethod())) {
                int productId = Integer.parseInt(parts[1]);
                Product product = findProduct(productId);
                HttpSupport.sendJson(exchange, 200, product.toJson());
                return;
            }

            if (parts.length == 3 && "POST".equals(exchange.getRequestMethod())) {
                int productId = Integer.parseInt(parts[1]);
                String command = parts[2];
                Product product = findProduct(productId);
                handleStockCommand(exchange, product, command);
                return;
            }

            HttpSupport.sendMethodNotAllowed(exchange);
        } catch (IllegalArgumentException exception) {
            HttpSupport.sendJson(exchange, 400, Json.error("BAD_REQUEST", exception.getMessage()));
        } catch (ProductNotFoundException exception) {
            HttpSupport.sendJson(exchange, 404, Json.error("PRODUCT_NOT_FOUND", exception.getMessage()));
        } catch (OutOfStockException exception) {
            HttpSupport.sendJson(exchange, 409, Json.error("OUT_OF_STOCK", exception.getMessage()));
        } catch (Exception exception) {
            HttpSupport.sendJson(exchange, 500, Json.error("PRODUCT_SERVICE_ERROR", exception.getMessage()));
        }
    }

    private void handleStockCommand(HttpExchange exchange, Product product, String command) throws IOException {
        String requestBody = HttpSupport.readBody(exchange);

        if ("decrease-stock".equals(command)) {
            int quantity = Json.intValue(requestBody, "quantity");
            if (!product.decreaseStock(quantity)) {
                throw new OutOfStockException("재고가 부족합니다. 현재 재고=" + product.stock() + ", 요청 수량=" + quantity);
            }
            HttpSupport.sendJson(exchange, 200, product.toJson());
            return;
        }

        if ("increase-stock".equals(command)) {
            int quantity = Json.intValue(requestBody, "quantity");
            product.increaseStock(quantity);
            HttpSupport.sendJson(exchange, 200, product.toJson());
            return;
        }

        if ("stock".equals(command)) {
            int stock = Json.intValue(requestBody, "stock");
            product.setStock(stock);
            HttpSupport.sendJson(exchange, 200, product.toJson());
            return;
        }

        HttpSupport.sendMethodNotAllowed(exchange);
    }

    private Product findProduct(int productId) {
        return repository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다. id=" + productId));
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8085;
        ProductService service = new ProductService(port);
        service.start();
        System.out.println("Product Service started on http://localhost:" + port);
        Thread.currentThread().join();
    }
}

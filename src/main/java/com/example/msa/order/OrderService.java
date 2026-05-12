package com.example.msa.order;

import com.example.msa.common.HttpSupport;
import com.example.msa.common.Json;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.stream.Collectors;

public class OrderService {
    private final int port;
    private final OrderRepository orderRepository;
    private final NotificationRepository notificationRepository;
    private final ProductClient productClient;
    private HttpServer server;

    public OrderService(int port, String productServiceBaseUrl) {
        this.port = port;
        this.orderRepository = new OrderRepository();
        this.notificationRepository = new NotificationRepository();
        this.productClient = new ProductClient(productServiceBaseUrl);
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/orders", this::handleOrders);
        server.createContext("/notifications", this::handleNotifications);
        server.setExecutor(null);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handleOrders(HttpExchange exchange) throws IOException {
        try {
            String[] parts = HttpSupport.pathParts(exchange);
            if (parts.length == 1 && "GET".equals(exchange.getRequestMethod())) {
                String body = orderRepository.findAll().stream()
                        .map(Order::toJson)
                        .collect(Collectors.joining(",", "[", "]"));
                HttpSupport.sendJson(exchange, 200, body);
                return;
            }

            if (parts.length == 1 && "POST".equals(exchange.getRequestMethod())) {
                createOrder(exchange);
                return;
            }

            if (parts.length == 2 && "GET".equals(exchange.getRequestMethod())) {
                int orderId = Integer.parseInt(parts[1]);
                orderRepository.findById(orderId)
                        .ifPresentOrElse(
                                order -> send(exchange, 200, order.toJson()),
                                () -> send(exchange, 404, Json.error("ORDER_NOT_FOUND", "주문을 찾을 수 없습니다."))
                        );
                return;
            }

            HttpSupport.sendMethodNotAllowed(exchange);
        } catch (IllegalArgumentException exception) {
            HttpSupport.sendJson(exchange, 400, Json.error("BAD_REQUEST", exception.getMessage()));
        } catch (Exception exception) {
            HttpSupport.sendJson(exchange, 500, Json.error("ORDER_SERVICE_ERROR", exception.getMessage()));
        }
    }

    private void createOrder(HttpExchange exchange) throws IOException {
        String requestBody = HttpSupport.readBody(exchange);
        int productId = Json.intValue(requestBody, "productId");
        int quantity = Json.intValue(requestBody, "quantity");
        boolean simulateFailure = Json.booleanValue(requestBody, "simulateFailureAfterStockDecrease", false);
        validateQuantity(quantity);

        Order order = orderRepository.create(productId, quantity);
        ProductClientResult decreaseResult = productClient.decreaseStock(productId, quantity);

        if (!decreaseResult.success()) {
            String message = "재고 감소 실패로 구매가 취소되었습니다. 원인: " + decreaseResult.message();
            order.fail(message);
            notificationRepository.add("주문 " + order.toJson() + " - " + message);
            HttpSupport.sendJson(exchange, 409, order.toJson());
            return;
        }

        if (simulateFailure) {
            ProductClientResult rollbackResult = productClient.increaseStock(productId, quantity);
            String message = rollbackResult.success()
                    ? "주문 처리 장애로 보상 트랜잭션을 수행했습니다. 재고 복구 완료."
                    : "주문 처리 장애가 발생했지만 재고 복구에 실패했습니다. 원인: " + rollbackResult.message();
            order.fail(message);
            notificationRepository.add("주문 " + order.toJson() + " - " + message);
            HttpSupport.sendJson(exchange, 500, order.toJson());
            return;
        }

        order.complete();
        HttpSupport.sendJson(exchange, 201, order.toJson());
    }

    private void handleNotifications(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            HttpSupport.sendMethodNotAllowed(exchange);
            return;
        }
        HttpSupport.sendJson(exchange, 200, notificationRepository.toJson());
    }

    private void validateQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("수량은 1개 이상이어야 합니다.");
        }
    }

    private void send(HttpExchange exchange, int statusCode, String body) {
        try {
            HttpSupport.sendJson(exchange, statusCode, body);
        } catch (IOException exception) {
            throw new RuntimeException(exception);
        }
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8086;
        String productUrl = args.length > 1 ? args[1] : "http://localhost:8085";
        OrderService service = new OrderService(port, productUrl);
        service.start();
        System.out.println("Order Service started on http://localhost:" + port);
        Thread.currentThread().join();
    }
}

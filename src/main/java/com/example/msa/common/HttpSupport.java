package com.example.msa.common;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class HttpSupport {
    private HttpSupport() {
    }

    public static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    public static void sendJson(HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    public static void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendJson(exchange, 405, Json.error("METHOD_NOT_ALLOWED", "지원하지 않는 HTTP 메서드입니다."));
    }

    public static String[] pathParts(HttpExchange exchange) {
        String path = exchange.getRequestURI().getPath();
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        if (path.isBlank()) {
            return new String[0];
        }
        return path.split("/");
    }
}

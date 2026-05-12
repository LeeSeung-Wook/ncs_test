package com.example.msa.order;

import com.example.msa.common.Json;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class NotificationRepository {
    private final List<String> notifications = new ArrayList<>();

    public synchronized void add(String message) {
        notifications.add(LocalDateTime.now() + " " + message);
    }

    public synchronized String toJson() {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < notifications.size(); i++) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append(Json.quote(notifications.get(i)));
        }
        return builder.append("]").toString();
    }
}

package com.akash.splitify.core_service.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/notifications")
public class NotificationProxyController {

    private final RestClient restClient;

    public NotificationProxyController(@Value("${notification.service.url:http://localhost:8086}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl.replaceAll("/+$", ""))
                .build();
    }

    @GetMapping
    public ResponseEntity<String> getMyNotifications(@RequestHeader("X-User-Id") Long userId) {
        return restClient.get()
                .uri("/api/notifications")
                .header("X-User-Id", String.valueOf(userId))
                .retrieve()
                .toEntity(String.class);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<String> getUnreadCount(@RequestHeader("X-User-Id") Long userId) {
        return restClient.get()
                .uri("/api/notifications/unread-count")
                .header("X-User-Id", String.valueOf(userId))
                .retrieve()
                .toEntity(String.class);
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<String> markAsRead(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        return restClient.put()
                .uri("/api/notifications/" + id + "/read")
                .header("X-User-Id", String.valueOf(userId))
                .retrieve()
                .toEntity(String.class);
    }

    @PutMapping("/read-all")
    public ResponseEntity<String> markAllAsRead(@RequestHeader("X-User-Id") Long userId) {
        return restClient.put()
                .uri("/api/notifications/read-all")
                .header("X-User-Id", String.valueOf(userId))
                .retrieve()
                .toEntity(String.class);
    }
}

package com.akash.splitify.notification_service.controller;

import com.akash.splitify.notification_service.dto.NotificationResponse;
import com.akash.splitify.notification_service.dto.SendNotificationRequest;
import com.akash.splitify.notification_service.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @PostMapping("/internal")
    public NotificationResponse send(@Valid @RequestBody SendNotificationRequest request) {
        return notificationService.send(request);
    }

    @GetMapping
    public List<NotificationResponse> getMyNotifications(@RequestHeader("X-User-Id") Long userId) {
        return notificationService.getUserNotifications(userId);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> getUnreadCount(@RequestHeader("X-User-Id") Long userId) {
        return Map.of("count", notificationService.getUnreadCount(userId));
    }

    @PutMapping("/{id}/read")
    public NotificationResponse markAsRead(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        return notificationService.markAsRead(id, userId);
    }

    @PutMapping("/read-all")
    public Map<String, String> markAllAsRead(@RequestHeader("X-User-Id") Long userId) {
        notificationService.markAllAsRead(userId);
        return Map.of("status", "ok");
    }
}

package com.akash.splitify.notification_service.service;

import com.akash.splitify.notification_service.dto.NotificationResponse;
import com.akash.splitify.notification_service.dto.SendNotificationRequest;
import com.akash.splitify.notification_service.entity.Notification;
import com.akash.splitify.notification_service.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private EmailService emailService;

    public NotificationResponse send(SendNotificationRequest request) {
        if (request.getDedupeKey() != null && !request.getDedupeKey().isBlank()
                && notificationRepository.existsByDedupeKey(request.getDedupeKey())) {
            return null;
        }

        Notification notification = new Notification();
        notification.setUserId(request.getUserId());
        notification.setRecipientEmail(request.getRecipientEmail());
        notification.setType(request.getType());
        notification.setTitle(request.getTitle());
        notification.setMessage(request.getMessage());
        notification.setGroupId(request.getGroupId());
        notification.setExpenseId(request.getExpenseId());
        notification.setRead(false);
        notification.setEmailSent(false);
        notification.setDedupeKey(request.getDedupeKey());
        notification.setCreatedAt(LocalDateTime.now());

        Notification saved = notificationRepository.save(notification);

        if (request.isSendEmail() && request.getRecipientEmail() != null && !request.getRecipientEmail().isBlank()) {
            String subject = request.getEmailSubject() != null && !request.getEmailSubject().isBlank()
                    ? request.getEmailSubject()
                    : request.getTitle();
            String body = request.getEmailBody() != null && !request.getEmailBody().isBlank()
                    ? request.getEmailBody()
                    : request.getMessage();
            emailService.sendEmailAsync(saved.getId(), request.getRecipientEmail(), subject, body);
        }

        return toResponse(saved);
    }

    public List<NotificationResponse> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    public NotificationResponse markAsRead(Long id, Long userId) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found"));
        if (notification.getUserId() == null || !notification.getUserId().equals(userId)) {
            throw new RuntimeException("Not authorized to update this notification");
        }
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(userId);
        for (Notification n : unread) {
            n.setRead(true);
        }
        notificationRepository.saveAll(unread);
    }

    private NotificationResponse toResponse(Notification n) {
        NotificationResponse res = new NotificationResponse();
        res.setId(n.getId());
        res.setUserId(n.getUserId());
        res.setType(n.getType());
        res.setTitle(n.getTitle());
        res.setMessage(n.getMessage());
        res.setGroupId(n.getGroupId());
        res.setExpenseId(n.getExpenseId());
        res.setRead(n.isRead());
        res.setEmailSent(n.isEmailSent());
        res.setCreatedAt(n.getCreatedAt());
        return res;
    }
}

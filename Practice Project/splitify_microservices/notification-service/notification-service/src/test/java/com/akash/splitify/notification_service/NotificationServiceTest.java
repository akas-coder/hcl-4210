package com.akash.splitify.notification_service;

import com.akash.splitify.notification_service.dto.NotificationResponse;
import com.akash.splitify.notification_service.dto.SendNotificationRequest;
import com.akash.splitify.notification_service.entity.Notification;
import com.akash.splitify.notification_service.repository.NotificationRepository;
import com.akash.splitify.notification_service.service.EmailService;
import com.akash.splitify.notification_service.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void persistsNotificationAndTriggersAsyncEmail() {
        SendNotificationRequest req = new SendNotificationRequest();
        req.setUserId(2L);
        req.setRecipientEmail("rahul@example.com");
        req.setType("EXPENSE_ADDED");
        req.setTitle("New Expense Added – Goa Trip");
        req.setMessage("Akash added Hotel (₹3000)");
        req.setGroupId(10L);
        req.setSendEmail(true);
        req.setDedupeKey("EXP-1-2");

        when(notificationRepository.existsByDedupeKey("EXP-1-2")).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setId(101L);
            return n;
        });

        NotificationResponse res = notificationService.send(req);
        assertNotNull(res);
        assertFalse(res.isRead());
        verify(emailService).sendEmailAsync(eq(101L), eq("rahul@example.com"), anyString(), anyString());
    }

    @Test
    void preventsDuplicateNotificationByDedupeKey() {
        SendNotificationRequest req = new SendNotificationRequest();
        req.setDedupeKey("DUP-1");
        when(notificationRepository.existsByDedupeKey("DUP-1")).thenReturn(true);

        assertNull(notificationService.send(req));
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void preventsMarkingAnotherUsersNotificationAsRead() {
        Notification n = new Notification();
        n.setId(101L);
        n.setUserId(2L);
        when(notificationRepository.findById(101L)).thenReturn(Optional.of(n));

        assertThrows(RuntimeException.class, () -> notificationService.markAsRead(101L, 3L));
    }
}

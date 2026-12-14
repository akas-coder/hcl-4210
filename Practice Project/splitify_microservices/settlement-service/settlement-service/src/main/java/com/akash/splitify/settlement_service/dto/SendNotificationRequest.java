package com.akash.splitify.settlement_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendNotificationRequest {
    private Long userId;
    private String recipientEmail;
    private String type;
    private String title;
    private String message;
    private String emailSubject;
    private String emailBody;
    private Long groupId;
    private Long expenseId;
    private boolean sendEmail = true;
    private String dedupeKey;
}

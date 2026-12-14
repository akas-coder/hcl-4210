package com.akash.splitify.settlement_service.client;

import com.akash.splitify.settlement_service.dto.SendNotificationRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification-service")
public interface NotificationClient {

    @PostMapping("/api/notifications/internal")
    void send(@RequestBody SendNotificationRequest request);
}

package com.spendsmart.recurring.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Map;

@FeignClient(name = "notification-service")
public interface NotificationServiceClient {
    
    @PostMapping("/api/notifications")
    void createNotification(
        @RequestHeader("X-User-Id") String userId,
        @RequestHeader("X-User-Email") String userEmail,
        @RequestBody Map<String, Object> notificationRequest
    );
}

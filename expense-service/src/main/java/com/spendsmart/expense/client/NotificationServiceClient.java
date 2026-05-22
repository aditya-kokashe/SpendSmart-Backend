package com.spendsmart.expense.client;

import com.spendsmart.expense.dto.NotificationRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification-service")
public interface NotificationServiceClient {

    @PostMapping("/api/notifications")
    void createNotification(
        @RequestHeader("X-User-Id") String userId,
        @RequestHeader("X-User-Email") String userEmail,
        @RequestBody NotificationRequest request
    );
}

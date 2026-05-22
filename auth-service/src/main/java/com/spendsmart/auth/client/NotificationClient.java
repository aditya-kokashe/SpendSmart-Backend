package com.spendsmart.auth.client;

import com.spendsmart.auth.dto.NotificationRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "notification-service")
public interface NotificationClient {

    @PostMapping("/api/notifications")
    void createNotification(
            @RequestHeader("X-User-Email") String email,
            @RequestBody NotificationRequest request
    );
}

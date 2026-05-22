package com.spendsmart.notification.controller;

import com.spendsmart.notification.dto.NotificationRequest;
import com.spendsmart.notification.entity.Notification;
import com.spendsmart.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Notification Management", description = "APIs for managing notifications")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notificationService;

    private void validateEmailHeader(String email) {
        if (email == null || email.isEmpty()) {
            log.error("Missing X-User-Email header");
            throw new RuntimeException("Missing X-User-Email header. Use API Gateway or provide header manually (e.g., user@example.com)");
        }
    }

    @PostMapping
    @Operation(summary = "Create a new notification")
    public Notification createNotification(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @Valid @RequestBody NotificationRequest request) {

        validateEmailHeader(email);
        log.info("Creating notification for user: {}", email);
        return notificationService.addNotification(email, request);
    }

    @GetMapping
    @Operation(summary = "Get all notifications for user")
    public List<Notification> getNotifications(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateEmailHeader(email);
        log.info("Retrieving notifications for user: {}", email);
        return notificationService.getNotifications(email);
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark notification as read")
    public Notification markAsRead(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id) {

        validateEmailHeader(email);
        log.info("Marking notification {} as read for user: {}", id, email);
        return notificationService.markAsRead(id, email);
    }

    @PutMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public void markAllAsRead(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateEmailHeader(email);
        log.info("Marking all notifications as read for user: {}", email);
        notificationService.markAllAsRead(email);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete notification")
    public void deleteNotification(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id) {

        validateEmailHeader(email);
        log.info("Deleting notification {} for user: {}", id, email);
        notificationService.deleteNotification(id, email);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count")
    public Map<String, Long> getUnreadCount(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateEmailHeader(email);
        log.info("Getting unread count for user: {}", email);
        long count = notificationService.getUnreadCount(email);
        return Map.of("count", count);
    }
}

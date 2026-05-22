package com.spendsmart.notification.service;

import com.spendsmart.notification.dto.NotificationRequest;
import com.spendsmart.notification.entity.Notification;
import com.spendsmart.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    @Transactional
    public Notification addNotification(String userEmail, NotificationRequest request) {
        log.info("Adding notification for user: {}", userEmail);

        Long userId = getUserIdFromHeader();

        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(request.getTitle());
        notification.setMessage(request.getMessage());
        notification.setType(request.getType());
        notification.setCategory(request.getCategory());

        //Use custom createdAt date if provided, otherwise use current time
        notification.setCreatedAt(request.getCreatedAt() != null ? request.getCreatedAt() : java.time.LocalDateTime.now());
        notification.setIsRead(request.getIsRead() != null ? request.getIsRead() : false);

        Notification savedNotification = notificationRepository.save(notification);

        return savedNotification;
    }

    @Override
    public List<Notification> getNotifications(String userEmail) {
        log.info("Retrieving notifications for user: {}", userEmail);
        Long userId = getUserIdFromHeader();
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    @Transactional
    public Notification markAsRead(Long id, String userEmail) {
        log.info("Marking notification {} as read for user: {}", id, userEmail);

        Long userId = getUserIdFromHeader();
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        if (!notification.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to mark this notification as read");
        }

        notification.setIsRead(true);
        return notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(String userEmail) {
        log.info("Marking all notifications as read for user: {}", userEmail);
        Long userId = getUserIdFromHeader();
        List<Notification> notifications = notificationRepository.findByUserId(userId);
        notifications.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(notifications);
    }

    @Override
    @Transactional
    public void deleteNotification(Long id, String userEmail) {
        log.info("Deleting notification {} for user: {}", id, userEmail);

        Long userId = getUserIdFromHeader();
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        if (!notification.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to delete this notification");
        }

        notificationRepository.delete(notification);
    }

    @Override
    public long getUnreadCount(String userEmail) {
        log.info("Getting unread count for user: {}", userEmail);
        Long userId = getUserIdFromHeader();
        return notificationRepository.countByUserIdAndIsRead(userId, false);
    }

    private Long getUserIdFromHeader() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new RuntimeException("Request context not available");
        }
        
        HttpServletRequest request = attributes.getRequest();
        String userIdHeader = request.getHeader("X-User-Id");
        
        if (userIdHeader == null || userIdHeader.isEmpty()) {
            throw new RuntimeException("Missing X-User-Id header. Use API Gateway for proper authentication.");
        }
        
        try {
            return Long.valueOf(userIdHeader);
        } catch (NumberFormatException e) {
            throw new RuntimeException("Invalid X-User-Id header: " + userIdHeader);
        }
    }
}

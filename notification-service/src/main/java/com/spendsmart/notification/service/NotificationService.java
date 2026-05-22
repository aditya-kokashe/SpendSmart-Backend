package com.spendsmart.notification.service;

import com.spendsmart.notification.dto.NotificationRequest;
import com.spendsmart.notification.entity.Notification;

import java.util.List;

public interface NotificationService {

    Notification addNotification(String userEmail, NotificationRequest request);

    List<Notification> getNotifications(String userEmail);

    Notification markAsRead(Long id, String userEmail);

    void markAllAsRead(String userEmail);

    void deleteNotification(Long id, String userEmail);

    long getUnreadCount(String userEmail);
}

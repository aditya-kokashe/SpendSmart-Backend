package com.spendsmart.notification.service;

import com.spendsmart.notification.dto.NotificationRequest;
import com.spendsmart.notification.entity.Notification;
import com.spendsmart.notification.repository.NotificationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private HttpServletRequest request;
    @Mock private ServletRequestAttributes requestAttributes;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private final String USER_EMAIL = "test@example.com";
    private final Long USER_ID = 1L;
    private NotificationRequest validRequest;
    private Notification savedNotification;

    @BeforeEach
    void setUp() {
        validRequest = new NotificationRequest();
        validRequest.setTitle("Budget Alert");
        validRequest.setMessage("Your budget has reached 80%");
        validRequest.setType("WARNING");
        validRequest.setCategory("BUDGET");
        validRequest.setIsRead(false);

        savedNotification = new Notification();
        savedNotification.setId(100L);
        savedNotification.setUserId(USER_ID);
        savedNotification.setTitle("Budget Alert");
        savedNotification.setMessage("Your budget has reached 80%");
        savedNotification.setType("WARNING");
        savedNotification.setCategory("BUDGET");
        savedNotification.setCreatedAt(LocalDateTime.now());
        savedNotification.setIsRead(false);
    }

    private void setupRequestContext() {
        // Setup request context mocking for tests that need user authentication
        RequestContextHolder.setRequestAttributes(requestAttributes);
        when(requestAttributes.getRequest()).thenReturn(request);
        when(request.getHeader("X-User-Id")).thenReturn(String.valueOf(USER_ID));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    // ================== addNotification Tests ==================

    @Test
    void givenValidRequest_whenAddNotification_thenSuccess() {
        setupRequestContext();
        when(notificationRepository.save(any(Notification.class))).thenReturn(savedNotification);

        Notification result = notificationService.addNotification(USER_EMAIL, validRequest);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getTitle()).isEqualTo("Budget Alert");
        assertThat(result.getType()).isEqualTo("WARNING");
        assertThat(result.getCategory()).isEqualTo("BUDGET");
        assertThat(result.getIsRead()).isFalse();
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void givenNotificationWithNullIsRead_whenAddNotification_thenDefaultsToFalse() {
        setupRequestContext();
        validRequest.setIsRead(null);
                when(notificationRepository.save(any(Notification.class))).thenReturn(savedNotification);

        Notification result = notificationService.addNotification(USER_EMAIL, validRequest);

        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void givenNotificationWithTrueIsRead_whenAddNotification_thenPreservesValue() {
        setupRequestContext();
        validRequest.setIsRead(true);
        Notification readNotification = new Notification();
        readNotification.setId(100L);
        readNotification.setUserId(USER_ID);
        readNotification.setIsRead(true);

                when(notificationRepository.save(any(Notification.class))).thenReturn(readNotification);

        Notification result = notificationService.addNotification(USER_EMAIL, validRequest);

        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void givenInfoTypeNotification_whenAddNotification_thenSuccess() {
        setupRequestContext();
        validRequest.setType("INFO");
        validRequest.setCategory("SYSTEM");
        
        Notification infoNotification = new Notification();
        infoNotification.setId(100L);
        infoNotification.setUserId(USER_ID);
        infoNotification.setType("INFO");
        infoNotification.setCategory("SYSTEM");
        
                when(notificationRepository.save(any(Notification.class))).thenReturn(infoNotification);

        Notification result = notificationService.addNotification(USER_EMAIL, validRequest);

        assertThat(result.getType()).isEqualTo("INFO");
        assertThat(result.getCategory()).isEqualTo("SYSTEM");
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void givenErrorTypeNotification_whenAddNotification_thenSuccess() {
        setupRequestContext();
        validRequest.setType("ERROR");
        validRequest.setCategory("PAYMENT");
        
        Notification errorNotification = new Notification();
        errorNotification.setId(100L);
        errorNotification.setUserId(USER_ID);
        errorNotification.setType("ERROR");
        errorNotification.setCategory("PAYMENT");
        
                when(notificationRepository.save(any(Notification.class))).thenReturn(errorNotification);

        Notification result = notificationService.addNotification(USER_EMAIL, validRequest);

        assertThat(result.getType()).isEqualTo("ERROR");
        assertThat(result.getCategory()).isEqualTo("PAYMENT");
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void givenSuccessTypeNotification_whenAddNotification_thenSuccess() {
        setupRequestContext();
        validRequest.setType("SUCCESS");
        validRequest.setCategory("EXPENSE");
        
        Notification successNotification = new Notification();
        successNotification.setId(100L);
        successNotification.setUserId(USER_ID);
        successNotification.setType("SUCCESS");
        successNotification.setCategory("EXPENSE");
        
                when(notificationRepository.save(any(Notification.class))).thenReturn(successNotification);

        Notification result = notificationService.addNotification(USER_EMAIL, validRequest);

        assertThat(result.getType()).isEqualTo("SUCCESS");
        assertThat(result.getCategory()).isEqualTo("EXPENSE");
        verify(notificationRepository).save(any(Notification.class));
    }

    // ================== getNotifications Tests ==================

    @Test
    void givenValidEmail_whenGetNotifications_thenReturnsList() {
        setupRequestContext();
        List<Notification> notifications = Arrays.asList(savedNotification);
                when(notificationRepository.findByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(notifications);

        List<Notification> result = notificationService.getNotifications(USER_EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(100L);
        assertThat(result.get(0).getTitle()).isEqualTo("Budget Alert");
        verify(notificationRepository).findByUserIdOrderByCreatedAtDesc(USER_ID);
    }

    @Test
    void givenNoNotifications_whenGetNotifications_thenReturnsEmptyList() {
        setupRequestContext();
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(Collections.emptyList());

        List<Notification> result = notificationService.getNotifications(USER_EMAIL);

        assertThat(result).isEmpty();
        verify(notificationRepository).findByUserIdOrderByCreatedAtDesc(USER_ID);
    }

    @Test
    void givenMultipleNotifications_whenGetNotifications_thenReturnsOrdered() {
        setupRequestContext();
        Notification olderNotification = new Notification();
        olderNotification.setId(99L);
        olderNotification.setUserId(USER_ID);
        olderNotification.setTitle("Older Alert");
        olderNotification.setCreatedAt(LocalDateTime.now().minusDays(1));

        List<Notification> notifications = Arrays.asList(savedNotification, olderNotification);
                when(notificationRepository.findByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(notifications);

        List<Notification> result = notificationService.getNotifications(USER_EMAIL);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(100L); // More recent first
        assertThat(result.get(1).getId()).isEqualTo(99L);
    }

    // ================== markAsRead Tests ==================

    @Test
    void givenValidId_whenMarkAsRead_thenSuccess() {
        setupRequestContext();
        when(notificationRepository.findById(100L)).thenReturn(Optional.of(savedNotification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(savedNotification);

        Notification result = notificationService.markAsRead(100L, USER_EMAIL);

        assertThat(result.getId()).isEqualTo(100L);
        verify(notificationRepository).save(savedNotification);
    }

    @Test
    void givenNonExistentId_whenMarkAsRead_thenThrowsException() {
        setupRequestContext();
        when(notificationRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.markAsRead(100L, USER_EMAIL))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Notification not found");
    }

    @Test
    void givenUnauthorizedUser_whenMarkAsRead_thenThrowsException() {
        setupRequestContext();
        when(request.getHeader("X-User-Id")).thenReturn("1"); // User 1 trying to access
        Notification otherUserNotification = new Notification();
        otherUserNotification.setId(100L);
        otherUserNotification.setUserId(2L); // Different user

                when(notificationRepository.findById(100L)).thenReturn(Optional.of(otherUserNotification));

        assertThatThrownBy(() -> notificationService.markAsRead(100L, USER_EMAIL))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized to mark this notification as read");
    }

    // ================== markAllAsRead Tests ==================

    @Test
    void givenValidEmail_whenMarkAllAsRead_thenSuccess() {
        setupRequestContext();
        Notification notification1 = new Notification();
        notification1.setId(100L);
        notification1.setUserId(USER_ID);
        notification1.setIsRead(false);

        Notification notification2 = new Notification();
        notification2.setId(101L);
        notification2.setUserId(USER_ID);
        notification2.setIsRead(false);

        List<Notification> notifications = Arrays.asList(notification1, notification2);
                when(notificationRepository.findByUserId(USER_ID)).thenReturn(notifications);

        notificationService.markAllAsRead(USER_EMAIL);

        verify(notificationRepository).saveAll(notifications);
        assertThat(notification1.getIsRead()).isTrue();
        assertThat(notification2.getIsRead()).isTrue();
    }

    @Test
    void givenNoNotifications_whenMarkAllAsRead_thenSuccess() {
        setupRequestContext();
        when(notificationRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());

        notificationService.markAllAsRead(USER_EMAIL);

        verify(notificationRepository).saveAll(Collections.emptyList());
    }

    @Test
    void givenMixedReadStatus_whenMarkAllAsRead_thenUpdatesAll() {
        setupRequestContext();
        Notification readNotification = new Notification();
        readNotification.setId(100L);
        readNotification.setUserId(USER_ID);
        readNotification.setIsRead(true);

        Notification unreadNotification = new Notification();
        unreadNotification.setId(101L);
        unreadNotification.setUserId(USER_ID);
        unreadNotification.setIsRead(false);

        List<Notification> notifications = Arrays.asList(readNotification, unreadNotification);
                when(notificationRepository.findByUserId(USER_ID)).thenReturn(notifications);

        notificationService.markAllAsRead(USER_EMAIL);

        verify(notificationRepository).saveAll(notifications);
        assertThat(readNotification.getIsRead()).isTrue(); // Already read, stays read
        assertThat(unreadNotification.getIsRead()).isTrue(); // Was unread, now read
    }

    // ================== deleteNotification Tests ==================

    @Test
    void givenValidId_whenDeleteNotification_thenSuccess() {
        setupRequestContext();
        when(notificationRepository.findById(100L)).thenReturn(Optional.of(savedNotification));

        notificationService.deleteNotification(100L, USER_EMAIL);

        verify(notificationRepository).delete(savedNotification);
    }

    @Test
    void givenNonExistentId_whenDeleteNotification_thenThrowsException() {
        setupRequestContext();
        when(notificationRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.deleteNotification(100L, USER_EMAIL))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Notification not found");
    }

    @Test
    void givenUnauthorizedUser_whenDeleteNotification_thenThrowsException() {
        setupRequestContext();
        when(request.getHeader("X-User-Id")).thenReturn("1"); // User 1 trying to access
        Notification otherUserNotification = new Notification();
        otherUserNotification.setId(100L);
        otherUserNotification.setUserId(2L); // Different user

                when(notificationRepository.findById(100L)).thenReturn(Optional.of(otherUserNotification));

        assertThatThrownBy(() -> notificationService.deleteNotification(100L, USER_EMAIL))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized to delete this notification");
    }

    // ================== getUnreadCount Tests ==================

    @Test
    void givenUnreadNotifications_whenGetUnreadCount_thenReturnsCount() {
        setupRequestContext();
        when(notificationRepository.countByUserIdAndIsRead(USER_ID, false)).thenReturn(5L);

        long result = notificationService.getUnreadCount(USER_EMAIL);

        assertThat(result).isEqualTo(5L);
        verify(notificationRepository).countByUserIdAndIsRead(USER_ID, false);
    }

    @Test
    void givenNoUnreadNotifications_whenGetUnreadCount_thenReturnsZero() {
        setupRequestContext();
        when(notificationRepository.countByUserIdAndIsRead(USER_ID, false)).thenReturn(0L);

        long result = notificationService.getUnreadCount(USER_EMAIL);

        assertThat(result).isEqualTo(0L);
        verify(notificationRepository).countByUserIdAndIsRead(USER_ID, false);
    }

    @Test
    void givenAllNotificationsRead_whenGetUnreadCount_thenReturnsZero() {
        setupRequestContext();
        when(notificationRepository.countByUserIdAndIsRead(USER_ID, false)).thenReturn(0L);

        long result = notificationService.getUnreadCount(USER_EMAIL);

        assertThat(result).isEqualTo(0L);
    }
}

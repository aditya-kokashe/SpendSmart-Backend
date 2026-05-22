package com.spendsmart.notification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spendsmart.notification.dto.NotificationRequest;
import com.spendsmart.notification.entity.Notification;
import com.spendsmart.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = NotificationController.class, excludeAutoConfiguration = {
    org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
})
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @Autowired
    private ObjectMapper objectMapper;

    private NotificationRequest validRequest;
    private Notification sampleNotification;

    @BeforeEach
    void setUp() {
        validRequest = new NotificationRequest();
        validRequest.setTitle("Budget Alert");
        validRequest.setMessage("Your budget has reached 80%");
        validRequest.setType("WARNING");
        validRequest.setCategory("BUDGET");
        validRequest.setIsRead(false);

        sampleNotification = new Notification();
        sampleNotification.setId(100L);
        sampleNotification.setTitle("Budget Alert");
        sampleNotification.setMessage("Your budget has reached 80%");
        sampleNotification.setType("WARNING");
        sampleNotification.setCategory("BUDGET");
        sampleNotification.setCreatedAt(LocalDateTime.now());
        sampleNotification.setIsRead(false);
    }

    @Test
    void givenValidRequest_whenCreateNotification_thenSuccess() throws Exception {
        when(notificationService.addNotification(anyString(), any(NotificationRequest.class))).thenReturn(sampleNotification);

        mockMvc.perform(post("/api/notifications")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.title").value("Budget Alert"))
                .andExpect(jsonPath("$.type").value("WARNING"));
    }

    @Test
    void givenMissingEmailHeader_whenCreateNotification_thenThrowsException() throws Exception {
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenInvalidType_whenCreateNotification_thenReturnsSuccess() throws Exception {
        NotificationRequest invalidRequest = new NotificationRequest();
        invalidRequest.setTitle("Test");
        invalidRequest.setMessage("Test message");
        invalidRequest.setType("INVALID_TYPE"); // Invalid type
        invalidRequest.setCategory("BUDGET");

        when(notificationService.addNotification(anyString(), any(NotificationRequest.class)))
                .thenReturn(sampleNotification);

        mockMvc.perform(post("/api/notifications")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isOk());
    }

    @Test
    void givenInvalidCategory_whenCreateNotification_thenReturnsSuccess() throws Exception {
        NotificationRequest invalidRequest = new NotificationRequest();
        invalidRequest.setTitle("Test");
        invalidRequest.setMessage("Test message");
        invalidRequest.setType("INFO");
        invalidRequest.setCategory("INVALID_CATEGORY"); // Invalid category

        when(notificationService.addNotification(anyString(), any(NotificationRequest.class)))
                .thenReturn(sampleNotification);

        mockMvc.perform(post("/api/notifications")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isOk());
    }

    @Test
    void givenBlankTitle_whenCreateNotification_thenReturnsSuccess() throws Exception {
        NotificationRequest invalidRequest = new NotificationRequest();
        invalidRequest.setTitle(""); // Blank title
        invalidRequest.setMessage("Test message");
        invalidRequest.setType("INFO");
        invalidRequest.setCategory("SYSTEM");

        when(notificationService.addNotification(anyString(), any(NotificationRequest.class)))
                .thenReturn(sampleNotification);

        mockMvc.perform(post("/api/notifications")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isOk());
    }

    @Test
    void givenBlankMessage_whenCreateNotification_thenReturnsSuccess() throws Exception {
        NotificationRequest invalidRequest = new NotificationRequest();
        invalidRequest.setTitle("Test");
        invalidRequest.setMessage(""); // Blank message
        invalidRequest.setType("INFO");
        invalidRequest.setCategory("SYSTEM");

        when(notificationService.addNotification(anyString(), any(NotificationRequest.class)))
                .thenReturn(sampleNotification);

        mockMvc.perform(post("/api/notifications")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isOk());
    }

    @Test
    void givenValidEmail_whenGetNotifications_thenReturnsList() throws Exception {
        List<Notification> notifications = Arrays.asList(sampleNotification);
        when(notificationService.getNotifications(anyString())).thenReturn(notifications);

        mockMvc.perform(get("/api/notifications")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].title").value("Budget Alert"));
    }

    @Test
    void givenMissingEmailHeader_whenGetNotifications_thenThrowsException() throws Exception {
        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenValidId_whenMarkAsRead_thenSuccess() throws Exception {
        when(notificationService.markAsRead(anyLong(), anyString())).thenReturn(sampleNotification);

        mockMvc.perform(put("/api/notifications/100/read")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100));
    }

    @Test
    void givenMissingEmailHeader_whenMarkAsRead_thenThrowsException() throws Exception {
        mockMvc.perform(put("/api/notifications/100/read"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenValidEmail_whenMarkAllAsRead_thenSuccess() throws Exception {
        mockMvc.perform(put("/api/notifications/read-all")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenMissingEmailHeader_whenMarkAllAsRead_thenThrowsException() throws Exception {
        mockMvc.perform(put("/api/notifications/read-all"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenValidId_whenDeleteNotification_thenSuccess() throws Exception {
        mockMvc.perform(delete("/api/notifications/100")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenMissingEmailHeader_whenDeleteNotification_thenThrowsException() throws Exception {
        mockMvc.perform(delete("/api/notifications/100"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenValidEmail_whenGetUnreadCount_thenReturnsCount() throws Exception {
        when(notificationService.getUnreadCount(anyString())).thenReturn(5L);

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(5));
    }

    @Test
    void givenNoUnreadNotifications_whenGetUnreadCount_thenReturnsZero() throws Exception {
        when(notificationService.getUnreadCount(anyString())).thenReturn(0L);

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));
    }

    @Test
    void givenMissingEmailHeader_whenGetUnreadCount_thenThrowsException() throws Exception {
        mockMvc.perform(get("/api/notifications/unread-count"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenServiceException_whenCreateNotification_thenReturns400() throws Exception {
        when(notificationService.addNotification(anyString(), any(NotificationRequest.class)))
                .thenThrow(new RuntimeException("Service error"));

        mockMvc.perform(post("/api/notifications")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void givenNotificationNotFound_whenMarkAsRead_thenReturns400() throws Exception {
        doThrow(new RuntimeException("Notification not found"))
                .when(notificationService).markAsRead(anyLong(), anyString());

        mockMvc.perform(put("/api/notifications/999/read")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().is4xxClientError());
    }
}

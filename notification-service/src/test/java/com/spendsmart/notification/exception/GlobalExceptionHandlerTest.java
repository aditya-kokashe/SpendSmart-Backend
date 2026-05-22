package com.spendsmart.notification.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;
    private WebRequest webRequest;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        webRequest = mock(WebRequest.class);
        when(webRequest.getDescription(false)).thenReturn("/api/notifications");
    }

    @Test
    void givenNotificationException_whenHandle_thenReturns400() {
        NotificationException ex = new NotificationException("Notification not found");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleNotificationException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Notification Error");
        assertThat(response.getBody().get("message")).isEqualTo("Notification not found");
        assertThat(response.getBody().get("path")).isEqualTo("/api/notifications");
    }

    @Test
    void givenValidationException_whenHandle_thenReturns400WithValidationErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("notificationRequest", "title", "must not be blank");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(java.util.Arrays.asList(fieldError));

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleValidationException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Validation Error");
        assertThat(response.getBody().get("message")).isEqualTo("Request validation failed");
        assertThat(response.getBody().get("validationErrors")).isInstanceOf(Map.class);
        
        @SuppressWarnings("unchecked")
        Map<String, String> validationErrors = (Map<String, String>) response.getBody().get("validationErrors");
        assertThat(validationErrors).hasSize(1);
        assertThat(validationErrors.get("title")).isEqualTo("must not be blank");
    }

    @Test
    void givenRuntimeException_whenHandle_thenReturns400() {
        RuntimeException ex = new RuntimeException("Unexpected runtime error");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleRuntimeException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isEqualTo("Unexpected runtime error");
    }

    @Test
    void givenNullPointerException_whenHandle_thenReturns400() {
        NullPointerException ex = new NullPointerException("notificationId");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleNullPointerException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isEqualTo("Required field is missing or null: notificationId");
    }

    @Test
    void givenSecurityException_whenHandle_thenReturns401() {
        SecurityException ex = new SecurityException("Unauthorized access");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleSecurityException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(401);
        assertThat(response.getBody().get("error")).isEqualTo("Unauthorized");
        assertThat(response.getBody().get("message")).isEqualTo("Unauthorized access");
    }

    @Test
    void givenGenericException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Unknown error occurred");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleGlobalException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred. Please try again later.");
    }

    @Test
    void givenMultipleValidationErrors_whenHandle_thenReturnsAllErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError titleError = new FieldError("notificationRequest", "title", "must not be blank");
        FieldError typeError = new FieldError("notificationRequest", "type", "must match pattern");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(java.util.Arrays.asList(titleError, typeError));

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleValidationException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        
        @SuppressWarnings("unchecked")
        Map<String, String> validationErrors = (Map<String, String>) response.getBody().get("validationErrors");
        assertThat(validationErrors).hasSize(2);
        assertThat(validationErrors.get("title")).isEqualTo("must not be blank");
        assertThat(validationErrors.get("type")).isEqualTo("must match pattern");
    }
}

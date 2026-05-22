package com.spendsmart.recurring.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
        when(webRequest.getDescription(false)).thenReturn("/api/recurring");
    }

    @Test
    void givenRecurringRuleNotFoundException_whenHandle_thenReturns404() {
        RecurringRuleNotFoundException ex = new RecurringRuleNotFoundException("Recurring rule not found");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleRecurringRuleNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(404);
        assertThat(response.getBody().get("error")).isEqualTo("Recurring Rule Not Found");
        assertThat(response.getBody().get("message")).isEqualTo("Recurring rule not found");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenReminderNotFoundException_whenHandle_thenReturns404() {
        ReminderNotFoundException ex = new ReminderNotFoundException("Reminder not found");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleReminderNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(404);
        assertThat(response.getBody().get("error")).isEqualTo("Reminder Not Found");
        assertThat(response.getBody().get("message")).isEqualTo("Reminder not found");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenInvalidReminderException_whenHandle_thenReturns400() {
        InvalidReminderException ex = new InvalidReminderException("Invalid reminder data");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleInvalidReminder(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Invalid Reminder");
        assertThat(response.getBody().get("message")).isEqualTo("Invalid reminder data");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenRecurringException_whenHandle_thenReturns500() {
        RecurringException ex = new RecurringException("Recurring service error");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleRecurringException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Recurring Service Error");
        assertThat(response.getBody().get("message")).isEqualTo("Recurring service error");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenIllegalArgumentException_whenHandle_thenReturns400() {
        IllegalArgumentException ex = new IllegalArgumentException("Invalid argument provided");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleIllegalArgumentException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Invalid Argument");
        assertThat(response.getBody().get("message")).isEqualTo("Invalid argument provided");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenRuntimeException_whenHandle_thenReturns400() {
        RuntimeException ex = new RuntimeException("Runtime error occurred");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleRuntimeException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isEqualTo("Runtime error occurred");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenNullPointerException_whenHandle_thenReturns400() {
        NullPointerException ex = new NullPointerException("Null pointer occurred");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleNullPointerException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isEqualTo("Required field is missing or null: Null pointer occurred");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenSecurityException_whenHandle_thenReturns401() {
        SecurityException ex = new SecurityException("Unauthorized access");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleSecurityException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(401);
        assertThat(response.getBody().get("error")).isEqualTo("Unauthorized");
        assertThat(response.getBody().get("message")).isEqualTo("Unauthorized access");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenGenericException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Unexpected error occurred");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleGenericException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred. Please try again later.");
        assertThat(response.getBody().get("path")).isEqualTo("/api/recurring");
    }

    @Test
    void givenRecurringExceptionWithNullMessage_whenHandle_thenReturns500() {
        RecurringException ex = new RecurringException(null);

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleRecurringException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Recurring Service Error");
        assertThat(response.getBody().get("message")).isNull();
    }

    @Test
    void givenIllegalArgumentExceptionWithEmptyMessage_whenHandle_thenReturns400() {
        IllegalArgumentException ex = new IllegalArgumentException("");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleIllegalArgumentException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Invalid Argument");
        assertThat(response.getBody().get("message")).isEqualTo("");
    }

    @Test
    void givenRuntimeExceptionWithLongMessage_whenHandle_thenReturns400() {
        String longMessage = "This is a very long error message that might occur in a real application scenario".repeat(10);
        RuntimeException ex = new RuntimeException(longMessage);

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleRuntimeException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isEqualTo(longMessage);
    }
}

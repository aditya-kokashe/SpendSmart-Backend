package com.spendsmart.summary.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    // ================== RuntimeException Tests ==================

    @Test
    void givenRuntimeException_whenHandle_thenReturns400() {
        RuntimeException ex = new RuntimeException("Test runtime error");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntime(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("Test runtime error");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("");
    }

    @Test
    void givenRuntimeExceptionWithNullMessage_whenHandle_thenReturns400() {
        RuntimeException ex = new RuntimeException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntime(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("message")).isNull();
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    // ================== NullPointerException Tests ==================

    @Test
    void givenNullPointerException_whenHandle_thenReturns400() {
        NullPointerException ex = new NullPointerException("Null pointer occurred");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleNullPointer(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("Required field is missing or null: Null pointer occurred");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("");
    }

    @Test
    void givenNullPointerExceptionWithNullMessage_whenHandle_thenReturns400() {
        NullPointerException ex = new NullPointerException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleNullPointer(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("Required field is missing or null: null");
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    // ================== SecurityException Tests ==================

    @Test
    void givenSecurityException_whenHandle_thenReturns401() {
        SecurityException ex = new SecurityException("Access denied");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleSecurity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(401);
        assertThat(response.getBody().get("message")).isEqualTo("Access denied");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("");
    }

    @Test
    void givenSecurityExceptionWithNullMessage_whenHandle_thenReturns401() {
        SecurityException ex = new SecurityException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleSecurity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(401);
        assertThat(response.getBody().get("message")).isNull();
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    
    // ================== Generic Exception Tests ==================

    @Test
    void givenGenericException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Database connection failed");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGeneral(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("message")).isEqualTo("Something went wrong: Database connection failed");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("");
    }

    @Test
    void givenGenericExceptionWithNullMessage_whenHandle_thenReturns500() {
        Exception ex = new Exception((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGeneral(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("message")).isEqualTo("Something went wrong: null");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("");
    }

    // ================== Edge Cases ==================

    @Test
    void givenIllegalArgumentException_whenHandle_thenReturns400() {
        IllegalArgumentException ex = new IllegalArgumentException("Invalid argument provided");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntime(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("Invalid argument provided");
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    @Test
    void givenDatabaseException_whenHandle_thenReturns500() {
        Exception ex = new Exception("SQL syntax error");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGeneral(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("message")).isEqualTo("Something went wrong: SQL syntax error");
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    @Test
    void givenNetworkException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Connection timeout");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGeneral(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("message")).isEqualTo("Something went wrong: Connection timeout");
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    @Test
    void givenAuthenticationSpecificExceptions_whenHandle_thenReturnsCorrectStatus() {
        // Test authentication-related exceptions
        RuntimeException authEx = new RuntimeException("Authentication failed");
        SecurityException securityEx = new SecurityException("Access denied");
        Exception generalEx = new Exception("Unexpected error");

        ResponseEntity<Map<String, Object>> authResponse = exceptionHandler.handleRuntime(authEx);
        ResponseEntity<Map<String, Object>> securityResponse = exceptionHandler.handleSecurity(securityEx);
        ResponseEntity<Map<String, Object>> generalResponse = exceptionHandler.handleGeneral(generalEx);

        assertThat(authResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(securityResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(generalResponse.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}

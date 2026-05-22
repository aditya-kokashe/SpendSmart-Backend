package com.spendsmart.auth.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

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
        RuntimeException ex = new RuntimeException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntime(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("error")).isNull();
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    @Test
    void givenRuntimeExceptionWithMessage_whenHandle_thenReturns400() {
        RuntimeException ex = new RuntimeException("User already exists");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntime(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("error")).isEqualTo("User already exists");
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    // ================== SecurityException Tests ==================

    @Test
    void givenSecurityException_whenHandle_thenReturns401() {
        SecurityException ex = new SecurityException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleSecurity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("error")).isNull();
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    @Test
    void givenSecurityExceptionWithMessage_whenHandle_thenReturns401() {
        SecurityException ex = new SecurityException("Invalid password");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleSecurity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("error")).isEqualTo("Invalid password");
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    // ================== Generic Exception Tests ==================

    @Test
    void givenGenericException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Database connection failed");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGeneral(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("error")).isEqualTo("Something went wrong");
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    @Test
    void givenNullPointerException_whenHandle_thenReturns500() {
        NullPointerException ex = new NullPointerException("Null pointer occurred");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGeneral(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("error")).isEqualTo("Something went wrong");
        assertThat(response.getBody().get("timestamp")).isNotNull();
    }

    // ================== Edge Cases ==================

    @Test
    void givenIllegalArgumentException_whenHandle_thenReturns400() {
        IllegalArgumentException ex = new IllegalArgumentException("Invalid argument provided");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntime(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("error")).isEqualTo("Invalid argument provided");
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

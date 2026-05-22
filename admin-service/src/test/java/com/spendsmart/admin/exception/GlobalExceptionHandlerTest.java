package com.spendsmart.admin.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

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

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntimeException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isEqualTo("Test runtime error");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenRuntimeExceptionWithNullMessage_whenHandle_thenReturns400() {
        RuntimeException ex = new RuntimeException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntimeException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isNull();
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    // ================== HttpClientErrorException Tests ==================

    @Test
    void givenHttpClientErrorException_whenHandle_thenReturnsOriginalStatus() {
        HttpClientErrorException ex = new HttpClientErrorException(HttpStatus.NOT_FOUND, "User not found");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleHttpClientErrorException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(404);
        assertThat(response.getBody().get("error")).isEqualTo("404 NOT_FOUND");
        assertThat(response.getBody().get("message")).isEqualTo("404 User not found");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenHttpClientErrorWithBadRequest_whenHandle_thenReturns400() {
        HttpClientErrorException ex = new HttpClientErrorException(HttpStatus.BAD_REQUEST, "Invalid request");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleHttpClientErrorException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("400 BAD_REQUEST");
        assertThat(response.getBody().get("message")).isEqualTo("400 Invalid request");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    // ================== ResourceAccessException Tests ==================

    @Test
    void givenResourceAccessException_whenHandle_thenReturns503() {
        ResourceAccessException ex = new ResourceAccessException("Service unavailable");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleResourceAccessException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(503);
        assertThat(response.getBody().get("error")).isEqualTo("Service Unavailable");
        assertThat(response.getBody().get("message")).isEqualTo("External service is currently unavailable. Please try again later.");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenResourceAccessExceptionWithNullMessage_whenHandle_thenReturns503() {
        ResourceAccessException ex = new ResourceAccessException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleResourceAccessException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(503);
        assertThat(response.getBody().get("error")).isEqualTo("Service Unavailable");
        assertThat(response.getBody().get("message")).isEqualTo("External service is currently unavailable. Please try again later.");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    // ================== UnauthorizedException Tests ==================

    @Test
    void givenUnauthorizedException_whenHandle_thenReturns401() {
        UnauthorizedException ex = new UnauthorizedException("Access denied: ADMIN role required");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleUnauthorizedException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(401);
        assertThat(response.getBody().get("error")).isEqualTo("Unauthorized");
        assertThat(response.getBody().get("message")).isEqualTo("Access denied: ADMIN role required");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenUnauthorizedExceptionWithNullMessage_whenHandle_thenReturns401() {
        UnauthorizedException ex = new UnauthorizedException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleUnauthorizedException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(401);
        assertThat(response.getBody().get("error")).isEqualTo("Unauthorized");
        assertThat(response.getBody().get("message")).isNull();
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    // ================== ServiceUnavailableException Tests ==================

    @Test
    void givenServiceUnavailableException_whenHandle_thenReturns503() {
        ServiceUnavailableException ex = new ServiceUnavailableException("Auth service is down");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleServiceUnavailableException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(503);
        assertThat(response.getBody().get("error")).isEqualTo("Service Unavailable");
        assertThat(response.getBody().get("message")).isEqualTo("Auth service is down");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenServiceUnavailableExceptionWithCause_whenHandle_thenReturns503() {
        RuntimeException cause = new RuntimeException("Connection timeout");
        ServiceUnavailableException ex = new ServiceUnavailableException("Unable to connect", cause);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleServiceUnavailableException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(503);
        assertThat(response.getBody().get("error")).isEqualTo("Service Unavailable");
        assertThat(response.getBody().get("message")).isEqualTo("Unable to connect");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    // ================== AdminServiceException Tests ==================

    @Test
    void givenAdminServiceException_whenHandle_thenReturns400() {
        AdminServiceException ex = new AdminServiceException("Invalid user status");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleAdminServiceException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Admin Service Error");
        assertThat(response.getBody().get("message")).isEqualTo("Invalid user status");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenAdminServiceExceptionWithNullMessage_whenHandle_thenReturns400() {
        AdminServiceException ex = new AdminServiceException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleAdminServiceException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Admin Service Error");
        assertThat(response.getBody().get("message")).isNull();
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    // ================== SecurityException Tests ==================

    @Test
    void givenSecurityException_whenHandle_thenReturns403() {
        SecurityException ex = new SecurityException("Access denied: insufficient permissions");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleSecurityException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(403);
        assertThat(response.getBody().get("error")).isEqualTo("Access Denied");
        assertThat(response.getBody().get("message")).isEqualTo("Access denied: insufficient permissions");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenSecurityExceptionWithNullMessage_whenHandle_thenReturns403() {
        SecurityException ex = new SecurityException((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleSecurityException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(403);
        assertThat(response.getBody().get("error")).isEqualTo("Access Denied");
        assertThat(response.getBody().get("message")).isNull();
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    // ================== Generic Exception Tests ==================

    @Test
    void givenGenericException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Database connection failed");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGenericException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred. Please try again later.");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenGenericExceptionWithNullMessage_whenHandle_thenReturns500() {
        Exception ex = new Exception((String) null);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGenericException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred. Please try again later.");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    // ================== Edge Cases ==================

    @Test
    void givenIllegalArgumentException_whenHandle_thenReturns400() {
        IllegalArgumentException ex = new IllegalArgumentException("Invalid parameter provided");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntimeException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isEqualTo("Invalid parameter provided");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenNetworkException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Connection timeout");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGenericException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred. Please try again later.");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenDatabaseException_whenHandle_thenReturns500() {
        Exception ex = new Exception("SQL syntax error");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGenericException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred. Please try again later.");
        assertThat(response.getBody().get("timestamp")).isNotNull();
        assertThat(response.getBody().get("path")).isEqualTo("/api/admin");
    }

    @Test
    void givenAuthenticationSpecificExceptions_whenHandle_thenReturnsCorrectStatus() {
        // Test different authentication-related exceptions
        RuntimeException authEx = new RuntimeException("Authentication failed");
        SecurityException securityEx = new SecurityException("Access denied");
        UnauthorizedException unauthorizedEx = new UnauthorizedException("Not authorized");
        Exception generalEx = new Exception("Unexpected error");

        ResponseEntity<Map<String, Object>> authResponse = exceptionHandler.handleRuntimeException(authEx);
        ResponseEntity<Map<String, Object>> securityResponse = exceptionHandler.handleSecurityException(securityEx);
        ResponseEntity<Map<String, Object>> unauthorizedResponse = exceptionHandler.handleUnauthorizedException(unauthorizedEx);
        ResponseEntity<Map<String, Object>> generalResponse = exceptionHandler.handleGenericException(generalEx);

        assertThat(authResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(securityResponse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(unauthorizedResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(generalResponse.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void givenHttpClientErrorWithDifferentStatusCodes_whenHandle_thenPreserveOriginalStatus() {
        // Test different HTTP error status codes
        HttpClientErrorException notFoundEx = new HttpClientErrorException(HttpStatus.NOT_FOUND, "Not found");
        HttpClientErrorException forbiddenEx = new HttpClientErrorException(HttpStatus.FORBIDDEN, "Forbidden");
        HttpClientErrorException unauthorizedEx = new HttpClientErrorException(HttpStatus.UNAUTHORIZED, "Unauthorized");

        ResponseEntity<Map<String, Object>> notFoundResponse = exceptionHandler.handleHttpClientErrorException(notFoundEx);
        ResponseEntity<Map<String, Object>> forbiddenResponse = exceptionHandler.handleHttpClientErrorException(forbiddenEx);
        ResponseEntity<Map<String, Object>> unauthorizedResponse = exceptionHandler.handleHttpClientErrorException(unauthorizedEx);

        assertThat(notFoundResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(forbiddenResponse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(unauthorizedResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}

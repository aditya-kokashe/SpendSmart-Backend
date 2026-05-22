package com.spendsmart.category.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void givenRuntimeException_whenHandle_thenReturns400() {
        RuntimeException ex = new RuntimeException("Test runtime error");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleRuntime(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("Test runtime error");
        assertThat(response.getBody().containsKey("timestamp")).isTrue();
    }

    @Test
    void givenNullPointerException_whenHandle_thenReturns400() {
        NullPointerException ex = new NullPointerException("categoryId");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleNullPointer(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("Required field is missing or null: categoryId");
    }

    @Test
    void givenSecurityException_whenHandle_thenReturns401() {
        SecurityException ex = new SecurityException("Unauthorized access");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleSecurity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(401);
        assertThat(response.getBody().get("message")).isEqualTo("Unauthorized access");
    }

    @Test
    void givenValidationException_whenHandle_thenReturns400() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("categoryRequest", "name", "must not be blank");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldError()).thenReturn(fieldError);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleValidation(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("message")).isEqualTo("Validation failed: must not be blank");
    }

    @Test
    void givenGenericException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Unknown error occurred");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGeneral(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("message")).isEqualTo("Something went wrong: Unknown error occurred");
    }
}

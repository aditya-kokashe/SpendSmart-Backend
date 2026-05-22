package com.spendsmart.budget.exception;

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
        when(webRequest.getDescription(false)).thenReturn("/api/budgets");
    }

    @Test
    void givenBudgetException_whenHandle_thenReturns400() {
        BudgetException ex = new BudgetException("Budget limit exceeded");

        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = 
                exceptionHandler.handleBudgetException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getError()).isEqualTo("Budget Error");
        assertThat(response.getBody().getMessage()).isEqualTo("Budget limit exceeded");
        assertThat(response.getBody().getPath()).isEqualTo("/api/budgets");
    }

    @Test
    void givenValidationException_whenHandle_thenReturns400WithValidationErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("budgetRequest", "amount", "must be positive");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(java.util.Arrays.asList(fieldError));

        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = 
                exceptionHandler.handleValidationException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getError()).isEqualTo("Validation Error");
        assertThat(response.getBody().getMessage()).isEqualTo("Request validation failed");
        assertThat(response.getBody().getValidationErrors()).hasSize(1);
        assertThat(response.getBody().getValidationErrors().get("amount")).isEqualTo("must be positive");
    }

    @Test
    void givenIllegalArgumentException_whenHandle_thenReturns400() {
        IllegalArgumentException ex = new IllegalArgumentException("Invalid category ID");

        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = 
                exceptionHandler.handleIllegalArgumentException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getError()).isEqualTo("Invalid Argument");
        assertThat(response.getBody().getMessage()).isEqualTo("Invalid category ID");
    }

    @Test
    void givenRuntimeException_whenHandle_thenReturns400() {
        RuntimeException ex = new RuntimeException("Unexpected runtime error");

        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = 
                exceptionHandler.handleRuntimeException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getError()).isEqualTo("Bad Request");
        assertThat(response.getBody().getMessage()).isEqualTo("Unexpected runtime error");
    }

    @Test
    void givenNullPointerException_whenHandle_thenReturns400() {
        NullPointerException ex = new NullPointerException("categoryId");

        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = 
                exceptionHandler.handleNullPointerException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getError()).isEqualTo("Bad Request");
        assertThat(response.getBody().getMessage()).isEqualTo("Required field is missing or null: categoryId");
    }

    @Test
    void givenSecurityException_whenHandle_thenReturns401() {
        SecurityException ex = new SecurityException("Unauthorized access");

        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = 
                exceptionHandler.handleSecurityException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(401);
        assertThat(response.getBody().getError()).isEqualTo("Unauthorized");
        assertThat(response.getBody().getMessage()).isEqualTo("Unauthorized access");
    }

    @Test
    void givenGenericException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Unknown error occurred");

        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = 
                exceptionHandler.handleGlobalException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(500);
        assertThat(response.getBody().getError()).isEqualTo("Internal Server Error");
        assertThat(response.getBody().getMessage()).isEqualTo("An unexpected error occurred. Please try again later.");
    }
}

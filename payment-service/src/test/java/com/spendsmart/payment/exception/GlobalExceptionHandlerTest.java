package com.spendsmart.payment.exception;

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
        when(webRequest.getDescription(false)).thenReturn("/api/payments");
    }

    @Test
    void givenPaymentException_whenHandle_thenReturns400() {
        PaymentException ex = new PaymentException("Payment processing failed");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handlePaymentException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Payment Error");
        assertThat(response.getBody().get("message")).isEqualTo("Payment processing failed");
        assertThat(response.getBody().get("path")).isEqualTo("/api/payments");
    }

    @Test
    void givenValidationException_whenHandle_thenReturns400WithValidationErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("paymentVerifyRequest", "razorpayOrderId", "must not be blank");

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
        assertThat(validationErrors.get("razorpayOrderId")).isEqualTo("must not be blank");
    }

    @Test
    void givenGenericException_whenHandle_thenReturns500() {
        Exception ex = new Exception("Unexpected error occurred");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleGlobalException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred. Please try again later.");
        assertThat(response.getBody().get("path")).isEqualTo("/api/payments");
    }

    @Test
    void givenMultipleValidationErrors_whenHandle_thenReturnsAllErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError orderIdError = new FieldError("paymentVerifyRequest", "razorpayOrderId", "must not be blank");
        FieldError paymentIdError = new FieldError("paymentVerifyRequest", "razorpayPaymentId", "must not be blank");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(java.util.Arrays.asList(orderIdError, paymentIdError));

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleValidationException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        
        @SuppressWarnings("unchecked")
        Map<String, String> validationErrors = (Map<String, String>) response.getBody().get("validationErrors");
        assertThat(validationErrors).hasSize(2);
        assertThat(validationErrors.get("razorpayOrderId")).isEqualTo("must not be blank");
        assertThat(validationErrors.get("razorpayPaymentId")).isEqualTo("must not be blank");
    }

    @Test
    void givenRuntimeException_whenHandle_thenReturns500() {
        RuntimeException ex = new RuntimeException("Runtime error occurred");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleGlobalException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred. Please try again later.");
    }

    @Test
    void givenNullPointerException_whenHandle_thenReturns500() {
        NullPointerException ex = new NullPointerException("Null pointer occurred");

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleGlobalException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
    }

    @Test
    void givenPaymentExceptionWithNullMessage_whenHandle_thenReturns400() {
        PaymentException ex = new PaymentException(null);

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handlePaymentException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Payment Error");
        assertThat(response.getBody().get("message")).isNull();
    }

    @Test
    void givenValidationExceptionWithEmptyErrors_whenHandle_thenReturnsEmptyValidationErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(java.util.Collections.emptyList());

        ResponseEntity<Map<String, Object>> response = 
                exceptionHandler.handleValidationException(ex, webRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        
        @SuppressWarnings("unchecked")
        Map<String, String> validationErrors = (Map<String, String>) response.getBody().get("validationErrors");
        assertThat(validationErrors).isEmpty();
    }
}

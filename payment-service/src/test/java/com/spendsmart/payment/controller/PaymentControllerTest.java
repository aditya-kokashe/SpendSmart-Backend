package com.spendsmart.payment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spendsmart.payment.dto.PaymentVerifyRequest;
import com.spendsmart.payment.entity.PremiumPayment;
import com.spendsmart.payment.repository.PremiumPaymentRepository;
import com.spendsmart.payment.service.RazorpayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PaymentController.class, excludeAutoConfiguration = {
    org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
})
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RazorpayService razorpayService;
    @MockBean
    private PremiumPaymentRepository premiumPaymentRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private PaymentVerifyRequest validVerifyRequest;
    private PremiumPayment samplePremiumPayment;

    @BeforeEach
    void setUp() {
        validVerifyRequest = new PaymentVerifyRequest();
        validVerifyRequest.setRazorpayOrderId("order_abcdefghijklmnop");
        validVerifyRequest.setRazorpayPaymentId("pay_abcdefghijklmnop");
        validVerifyRequest.setRazorpaySignature("1234567890abcdef1234567890abcdef1234567890abcdef1234567890abcdef");

        samplePremiumPayment = new PremiumPayment();
        samplePremiumPayment.setId(1L);
        samplePremiumPayment.setUserEmail("test@example.com");
        samplePremiumPayment.setIsPremium(true);
        samplePremiumPayment.setRazorpayOrderId("order_test123");
        samplePremiumPayment.setRazorpayPaymentId("pay_test123");
        samplePremiumPayment.setCreatedAt(LocalDateTime.now());
        samplePremiumPayment.setUpdatedAt(LocalDateTime.now());
    }

    // ================== createOrder Tests ==================

    @Test
    void givenValidEmail_whenCreateOrder_thenSuccess() throws Exception {
        Map<String, Object> orderResponse = Map.of(
                "orderId", "order_test123",
                "amount", 2000,
                "currency", "INR"
        );

        when(razorpayService.createOrder()).thenReturn(orderResponse);

        mockMvc.perform(post("/api/payments/create-order")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("order_test123"))
                .andExpect(jsonPath("$.amount").value(2000))
                .andExpect(jsonPath("$.currency").value("INR"));
    }

    @Test
    void givenMissingEmailHeader_whenCreateOrder_thenReturns500() throws Exception {
        mockMvc.perform(post("/api/payments/create-order"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenServiceError_whenCreateOrder_thenReturns500() throws Exception {
        when(razorpayService.createOrder()).thenThrow(new RuntimeException("Service unavailable"));

        mockMvc.perform(post("/api/payments/create-order")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().is5xxServerError());
    }

    // ================== verifyPayment Tests ==================

    @Test
    void givenValidPayment_whenVerifyPayment_thenSuccess() throws Exception {
        when(razorpayService.verifyPayment(anyString(), anyString(), anyString())).thenReturn(true);
        when(premiumPaymentRepository.findByUserEmail(anyString())).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validVerifyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(containsString("Payment verified successfully")));
    }

    @Test
    void givenInvalidPayment_whenVerifyPayment_thenReturnsFailure() throws Exception {
        when(razorpayService.verifyPayment(anyString(), anyString(), anyString())).thenReturn(false);

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validVerifyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(containsString("Payment verification failed")));
    }

    @Test
    void givenExistingUser_whenVerifyPayment_thenUpdatesPremiumStatus() throws Exception {
        when(razorpayService.verifyPayment(anyString(), anyString(), anyString())).thenReturn(true);
        when(premiumPaymentRepository.findByUserEmail(anyString())).thenReturn(Optional.of(samplePremiumPayment));

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validVerifyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void givenDatabaseError_whenVerifyPayment_thenReturnsPartialSuccess() throws Exception {
        when(razorpayService.verifyPayment(anyString(), anyString(), anyString())).thenReturn(true);
        when(premiumPaymentRepository.findByUserEmail(anyString())).thenReturn(Optional.empty());
        when(premiumPaymentRepository.save(any(PremiumPayment.class))).thenThrow(new RuntimeException("Database error"));

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validVerifyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(containsString("Payment verified but failed to update")));
    }

    @Test
    void givenMissingEmailHeader_whenVerifyPayment_thenReturns500() throws Exception {
        mockMvc.perform(post("/api/payments/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validVerifyRequest)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenInvalidRequest_whenVerifyPayment_thenReturnsValidationError() throws Exception {
        PaymentVerifyRequest invalidRequest = new PaymentVerifyRequest();
        invalidRequest.setRazorpayOrderId(""); // Blank field

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void givenNullFields_whenVerifyPayment_thenReturnsValidationError() throws Exception {
        PaymentVerifyRequest invalidRequest = new PaymentVerifyRequest();
        invalidRequest.setRazorpayOrderId(null);
        invalidRequest.setRazorpayPaymentId(null);
        invalidRequest.setRazorpaySignature(null);

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().is4xxClientError());
    }

    // ================== getPremiumStatus Tests ==================

    @Test
    void givenPremiumUser_whenGetPremiumStatus_thenReturnsTrue() throws Exception {
        PremiumPayment premiumPayment = new PremiumPayment();
        premiumPayment.setIsPremium(true);
        when(premiumPaymentRepository.findByUserEmail("test@example.com")).thenReturn(Optional.of(premiumPayment));

        mockMvc.perform(get("/api/payments/premium-status")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPremium").value(true));
    }

    @Test
    void givenNonPremiumUser_whenGetPremiumStatus_thenReturnsFalse() throws Exception {
        PremiumPayment premiumPayment = new PremiumPayment();
        premiumPayment.setIsPremium(false);
        when(premiumPaymentRepository.findByUserEmail("test@example.com")).thenReturn(Optional.of(premiumPayment));

        mockMvc.perform(get("/api/payments/premium-status")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPremium").value(false));
    }

    @Test
    void givenMissingEmailHeader_whenGetPremiumStatus_thenReturns500() throws Exception {
        mockMvc.perform(get("/api/payments/premium-status"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenDatabaseError_whenGetPremiumStatus_thenReturns500() throws Exception {
        when(premiumPaymentRepository.findByUserEmail(anyString()))
                .thenThrow(new RuntimeException("Database error"));

        mockMvc.perform(get("/api/payments/premium-status")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().is5xxServerError());
    }

    // ================== Edge Cases ==================

    @Test
    void givenLongEmail_whenCreateOrder_thenHandlesGracefully() throws Exception {
        String longEmail = "test".repeat(50) + "@example.com";
        Map<String, Object> orderResponse = Map.of("orderId", "order_test123");

        when(razorpayService.createOrder()).thenReturn(orderResponse);

        mockMvc.perform(post("/api/payments/create-order")
                        .header("X-User-Email", longEmail)
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk());
    }

    @Test
    void givenSpecialCharactersInEmail_whenVerifyPayment_thenHandlesGracefully() throws Exception {
        String email = "test+tag@example.com";
        when(razorpayService.verifyPayment(anyString(), anyString(), anyString())).thenReturn(true);
        when(premiumPaymentRepository.findByUserEmail(anyString())).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", email)
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validVerifyRequest)))
                .andExpect(status().isOk());
    }

    @Test
    void givenEmptyEmail_whenGetPremiumStatus_thenReturns200() throws Exception {
        when(premiumPaymentRepository.findByUserEmail("")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/payments/premium-status")
                        .header("X-User-Email", "")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPremium").value(false));
    }

    @Test
    void givenNullUserId_whenCreateOrder_thenReturns500() throws Exception {
        Map<String, Object> orderResponse = Map.of("orderId", "order_test123");

        when(razorpayService.createOrder()).thenReturn(orderResponse);

        mockMvc.perform(post("/api/payments/create-order")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenNullUserId_whenVerifyPayment_thenReturns500() throws Exception {
        when(razorpayService.verifyPayment(anyString(), anyString(), anyString())).thenReturn(true);

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validVerifyRequest)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenNullUserId_whenGetPremiumStatus_thenReturns500() throws Exception {
        when(premiumPaymentRepository.findByUserEmail("test@example.com")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/payments/premium-status")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenInvalidJson_whenVerifyPayment_thenReturns500() throws Exception {
        String invalidJson = "{ invalid json }";

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenEmptyRequestBody_whenVerifyPayment_thenReturns500() throws Exception {
        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenMissingContentType_whenVerifyPayment_thenReturns500() throws Exception {
        when(razorpayService.verifyPayment(anyString(), anyString(), anyString())).thenReturn(true);

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .content(objectMapper.writeValueAsString(validVerifyRequest)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenVeryLongOrderId_whenVerifyPayment_thenReturns400() throws Exception {
        PaymentVerifyRequest requestWithLongOrderId = new PaymentVerifyRequest();
        requestWithLongOrderId.setRazorpayOrderId("a".repeat(50)); // Reduced length
        requestWithLongOrderId.setRazorpayPaymentId("pay_test123");
        requestWithLongOrderId.setRazorpaySignature("valid_signature");

        when(razorpayService.verifyPayment(anyString(), anyString(), anyString())).thenReturn(true);
        when(premiumPaymentRepository.findByUserEmail(anyString())).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/payments/verify")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestWithLongOrderId)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void givenNullUserIdHeader_whenCreateOrder_thenReturns200() throws Exception {
        Map<String, Object> orderResponse = Map.of("orderId", "order_test123");

        when(razorpayService.createOrder()).thenReturn(orderResponse);

        mockMvc.perform(post("/api/payments/create-order")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", ""))
                .andExpect(status().isOk());
    }
}

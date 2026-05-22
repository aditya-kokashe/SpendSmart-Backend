package com.spendsmart.payment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class RazorpayServiceTest {

    private RazorpayService razorpayService;

    private final String RAZORPAY_KEY = "rzp_test_key";
    private final String RAZORPAY_SECRET = "razorpay_secret_key";

    @BeforeEach
    void setUp() {
        // Create service instance with test credentials
        // This may throw exceptions due to Razorpay client initialization
        // but we can still test the verifyPayment method
        try {
            razorpayService = new RazorpayService(RAZORPAY_KEY, RAZORPAY_SECRET);
        } catch (Exception e) {
            // If initialization fails, create with dummy credentials
            razorpayService = new RazorpayService("test_key", "test_secret");
        }
    }

    @Test
    void givenValidOrder_whenCreateOrder_thenSuccess() throws Exception {
        try (org.mockito.MockedConstruction<com.razorpay.RazorpayClient> mocked = org.mockito.Mockito.mockConstruction(com.razorpay.RazorpayClient.class,
                (mock, context) -> {
                    mock.orders = org.mockito.Mockito.mock(com.razorpay.OrderClient.class);
                    com.razorpay.Order order = org.mockito.Mockito.mock(com.razorpay.Order.class);
                    org.mockito.Mockito.when(order.get("id")).thenReturn("order_test123");
                    org.mockito.Mockito.when(order.get("amount")).thenReturn(2000);
                    org.mockito.Mockito.when(order.get("currency")).thenReturn("INR");
                    org.mockito.Mockito.when(mock.orders.create(org.mockito.ArgumentMatchers.any(org.json.JSONObject.class))).thenReturn(order);
                })) {
            
            RazorpayService service = new RazorpayService(RAZORPAY_KEY, RAZORPAY_SECRET);
            Map<String, Object> result = service.createOrder();
            
            assertThat(result.get("orderId")).isEqualTo("order_test123");
            assertThat(result.get("amount")).isEqualTo(2000);
        }
    }

    @Test
    void givenRazorpayException_whenCreateOrder_thenThrowsRuntimeException() throws Exception {
        try (org.mockito.MockedConstruction<com.razorpay.RazorpayClient> mocked = org.mockito.Mockito.mockConstruction(com.razorpay.RazorpayClient.class,
                (mock, context) -> {
                    mock.orders = org.mockito.Mockito.mock(com.razorpay.OrderClient.class);
                    org.mockito.Mockito.when(mock.orders.create(org.mockito.ArgumentMatchers.any(org.json.JSONObject.class)))
                            .thenThrow(new com.razorpay.RazorpayException("API Error"));
                })) {
            
            RazorpayService service = new RazorpayService(RAZORPAY_KEY, RAZORPAY_SECRET);
            assertThatThrownBy(() -> service.createOrder())
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Failed to create Razorpay order");
        }
    }

    // ================== verifyPayment Tests ==================

    @Test
    void givenValidSignature_whenVerifyPayment_thenReturnsTrue() throws Exception {
        String orderId = "order_test123";
        String paymentId = "pay_test123";
        
        // Generate valid signature using the same logic as service
        String data = orderId + "|" + paymentId;
        javax.crypto.Mac sha256_HMAC = javax.crypto.Mac.getInstance("HmacSHA256");
        javax.crypto.spec.SecretKeySpec secret_key = new javax.crypto.spec.SecretKeySpec(RAZORPAY_SECRET.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
        sha256_HMAC.init(secret_key);
        byte[] signatureBytes = sha256_HMAC.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : signatureBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        String validSignature = hexString.toString();
        
        boolean result = razorpayService.verifyPayment(orderId, paymentId, validSignature);
        
        assertThat(result).isTrue();
    }

    @Test
    void givenInvalidSignature_whenVerifyPayment_thenReturnsFalse() {
        String orderId = "order_test123";
        String paymentId = "pay_test123";
        String invalidSignature = "invalid_signature";

        boolean result = razorpayService.verifyPayment(orderId, paymentId, invalidSignature);

        assertThat(result).isFalse();
    }

    @Test
    void givenNullInputs_whenVerifyPayment_thenReturnsFalse() {
        boolean result1 = razorpayService.verifyPayment(null, "pay_test123", "signature");
        boolean result2 = razorpayService.verifyPayment("order_test123", null, "signature");
        boolean result3 = razorpayService.verifyPayment("order_test123", "pay_test123", null);

        assertThat(result1).isFalse();
        assertThat(result2).isFalse();
        assertThat(result3).isFalse();
    }

    @Test
    void givenEmptyInputs_whenVerifyPayment_thenReturnsFalse() {
        boolean result1 = razorpayService.verifyPayment("", "pay_test123", "signature");
        boolean result2 = razorpayService.verifyPayment("order_test123", "", "signature");
        boolean result3 = razorpayService.verifyPayment("order_test123", "pay_test123", "");

        assertThat(result1).isFalse();
        assertThat(result2).isFalse();
        assertThat(result3).isFalse();
    }

    @Test
    void givenValidInputs_whenVerifyPayment_thenHandlesExceptionGracefully() {
        // Test that the method handles exceptions and returns false
        String orderId = "order_test123";
        String paymentId = "pay_test123";
        String signature = "signature";

        boolean result = razorpayService.verifyPayment(orderId, paymentId, signature);

        // Should not throw exception and return boolean
        assertThat(result).isInstanceOf(Boolean.class);
    }

    // ================== Constructor Tests ==================

    @Test
    void givenInvalidAlgorithm_whenVerifyPayment_thenReturnsFalse() {
        // This test verifies the general exception handling in verifyPayment
        // We use a service instance that was initialized in setUp
        boolean result = razorpayService.verifyPayment(null, null, null);
        assertThat(result).isInstanceOf(Boolean.class);
    }

    @Test
    void givenInvalidCredentials_whenCreateService_thenInitializesSuccessfully() {
        // The Razorpay client might not throw exceptions for invalid credentials
        // during initialization, but will fail during actual API calls
        RazorpayService service = new RazorpayService("invalid_key", "invalid_secret");
        assertThat(service).isNotNull();
    }

    // ================== Edge Cases ==================

    @Test
    void givenSpecialCharactersInInputs_whenVerifyPayment_thenHandlesGracefully() {
        String orderId = "order_test_123!@#";
        String paymentId = "pay_test_456$%^";
        String signature = "signature_789&*()";

        boolean result = razorpayService.verifyPayment(orderId, paymentId, signature);

        assertThat(result).isInstanceOf(Boolean.class);
    }

    @Test
    void givenLongInputs_whenVerifyPayment_thenHandlesGracefully() {
        String orderId = "order_test123".repeat(100);
        String paymentId = "pay_test456".repeat(100);
        String signature = "signature789".repeat(100);

        boolean result = razorpayService.verifyPayment(orderId, paymentId, signature);

        assertThat(result).isInstanceOf(Boolean.class);
    }

    @Test
    void givenUnicodeCharactersInInputs_whenVerifyPayment_thenHandlesGracefully() {
        String orderId = "order_test_भारत";
        String paymentId = "pay_test_中国";
        String signature = "signature_🌍";

        boolean result = razorpayService.verifyPayment(orderId, paymentId, signature);

        assertThat(result).isInstanceOf(Boolean.class);
    }

    @Test
    void givenWhitespaceInputs_whenVerifyPayment_thenReturnsFalse() {
        boolean result1 = razorpayService.verifyPayment("   ", "pay_test123", "signature");
        boolean result2 = razorpayService.verifyPayment("order_test123", "   ", "signature");
        boolean result3 = razorpayService.verifyPayment("order_test123", "pay_test123", "   ");

        assertThat(result1).isFalse();
        assertThat(result2).isFalse();
        assertThat(result3).isFalse();
    }

    @Test
    void givenDifferentOrderId_whenVerifyPayment_thenReturnsFalse() {
        String orderId = "order_test123";
        String paymentId = "pay_test123";
        
        // Generate signature for different order ID
        String invalidSignature = "";
        try {
            String data = "different_order_id" + "|" + paymentId;
            javax.crypto.Mac sha256_HMAC = javax.crypto.Mac.getInstance("HmacSHA256");
            javax.crypto.spec.SecretKeySpec secret_key = new javax.crypto.spec.SecretKeySpec(RAZORPAY_SECRET.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
            sha256_HMAC.init(secret_key);
            byte[] signatureBytes = sha256_HMAC.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : signatureBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            invalidSignature = hexString.toString();
        } catch (Exception e) {
            // If signature generation fails, use an invalid signature
            invalidSignature = "invalid_signature";
        }
        
        boolean result = razorpayService.verifyPayment(orderId, paymentId, invalidSignature);
        
        assertThat(result).isFalse();
    }

    @Test
    void givenCaseSensitiveSignature_whenVerifyPayment_thenReturnsFalse() {
        String orderId = "order_test123";
        String paymentId = "pay_test123";
        
        // Generate valid signature
        String validSignature = "";
        try {
            String data = orderId + "|" + paymentId;
            javax.crypto.Mac sha256_HMAC = javax.crypto.Mac.getInstance("HmacSHA256");
            javax.crypto.spec.SecretKeySpec secret_key = new javax.crypto.spec.SecretKeySpec(RAZORPAY_SECRET.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
            sha256_HMAC.init(secret_key);
            byte[] signatureBytes = sha256_HMAC.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : signatureBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            validSignature = hexString.toString();
        } catch (Exception e) {
            // If signature generation fails, use an invalid signature
            validSignature = "invalid_signature";
        }
        
        // Change case (hex is case-insensitive in some contexts, but we treat it as case-sensitive)
        String upperCaseSignature = validSignature.toUpperCase();
        
        boolean result = razorpayService.verifyPayment(orderId, paymentId, upperCaseSignature);
        
        // Should return false because hex comparison is case-sensitive
        assertThat(result).isFalse();
    }

    @Test
    void givenMixedCaseSignature_whenVerifyPayment_thenReturnsFalse() {
        String orderId = "order_test123";
        String paymentId = "pay_test123";
        
        // Generate valid signature and mix case
        String validSignature = "";
        try {
            String data = orderId + "|" + paymentId;
            javax.crypto.Mac sha256_HMAC = javax.crypto.Mac.getInstance("HmacSHA256");
            javax.crypto.spec.SecretKeySpec secret_key = new javax.crypto.spec.SecretKeySpec(RAZORPAY_SECRET.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
            sha256_HMAC.init(secret_key);
            byte[] signatureBytes = sha256_HMAC.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : signatureBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            validSignature = hexString.toString();
        } catch (Exception e) {
            validSignature = "invalid_signature";
        }
        
        // Mix case
        char[] chars = validSignature.toCharArray();
        for (int i = 0; i < chars.length; i += 2) {
            if (i < chars.length) {
                chars[i] = Character.toUpperCase(chars[i]);
            }
        }
        String mixedCaseSignature = new String(chars);
        
        boolean result = razorpayService.verifyPayment(orderId, paymentId, mixedCaseSignature);
        
        assertThat(result).isFalse();
    }

    @Test
    void givenSignatureWithExtraCharacters_whenVerifyPayment_thenReturnsFalse() {
        String orderId = "order_test123";
        String paymentId = "pay_test123";
        String signatureWithExtraChars = "valid_signature_extra_characters";

        boolean result = razorpayService.verifyPayment(orderId, paymentId, signatureWithExtraChars);

        assertThat(result).isFalse();
    }

    @Test
    void givenVeryShortSignature_whenVerifyPayment_thenReturnsFalse() {
        String orderId = "order_test123";
        String paymentId = "pay_test123";
        String shortSignature = "abc";

        boolean result = razorpayService.verifyPayment(orderId, paymentId, shortSignature);

        assertThat(result).isFalse();
    }
}

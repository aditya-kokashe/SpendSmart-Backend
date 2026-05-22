package com.spendsmart.payment.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class RazorpayService {

    private final RazorpayClient razorpayClient;
    private final String razorpaySecret;

    public RazorpayService(@Value("${razorpay.key}") String key,
                          @Value("${razorpay.secret}") String secret) {
        try {
            this.razorpayClient = new RazorpayClient(key, secret);
            this.razorpaySecret = secret;
            log.info("Razorpay client initialized successfully");
        } catch (RazorpayException e) {
            log.error("Failed to initialize Razorpay client: {}", e.getMessage());
            throw new RuntimeException("Failed to initialize Razorpay client", e);
        }
    }

    public Map<String, Object> createOrder() {
        try {
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", 2000); // ₹20 in paise
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", "order_" + System.currentTimeMillis());

            Order order = razorpayClient.orders.create(orderRequest);

            Map<String, Object> response = new HashMap<>();
            response.put("orderId", order.get("id"));
            response.put("amount", order.get("amount"));
            response.put("currency", order.get("currency"));

            String orderId = order.get("id").toString();
            log.info("Razorpay order created: {}", orderId);
            return response;

        } catch (RazorpayException e) {
            log.error("Failed to create Razorpay order: {}", e.getMessage());
            throw new RuntimeException("Failed to create Razorpay order", e);
        }
    }

    public boolean verifyPayment(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        try {
            // Validate inputs first
            if (razorpayOrderId == null || razorpayPaymentId == null || razorpaySignature == null ||
                razorpayOrderId.trim().isEmpty() || razorpayPaymentId.trim().isEmpty() || razorpaySignature.trim().isEmpty()) {
                log.warn("Invalid input parameters for payment verification");
                return false;
            }

            String data = razorpayOrderId + "|" + razorpayPaymentId;
            log.debug("Verification data: {}", data);
            log.debug("Received signature: {}", razorpaySignature);
            
            Mac sha256_HMAC = Mac.getInstance("HmacSHA256");
            SecretKeySpec secret_key = new SecretKeySpec(razorpaySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256_HMAC.init(secret_key);
            byte[] signatureBytes = sha256_HMAC.doFinal(data.getBytes(StandardCharsets.UTF_8));
            
            // Convert to hex string to match Razorpay's signature format
            StringBuilder hexString = new StringBuilder();
            for (byte b : signatureBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            String generatedSignature = hexString.toString();
            
            log.debug("Generated signature: {}", generatedSignature);

            boolean isValid = generatedSignature.equals(razorpaySignature);

            if (isValid) {
                log.info("Payment verification successful for order: {}", razorpayOrderId);
            } else {
                log.warn("Payment verification failed for order: {}", razorpayOrderId);
                log.warn("Expected: {}, Got: {}", generatedSignature, razorpaySignature);
            }

            return isValid;

        } catch (Exception e) {
            log.error("Error verifying payment: {}", e.getMessage());
            return false;
        }
    }
}

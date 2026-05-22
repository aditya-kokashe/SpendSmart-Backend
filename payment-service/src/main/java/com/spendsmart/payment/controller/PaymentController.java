package com.spendsmart.payment.controller;

import com.spendsmart.payment.dto.PaymentVerifyRequest;
import com.spendsmart.payment.dto.PaymentVerifyResponse;
import com.spendsmart.payment.entity.PremiumPayment;
import com.spendsmart.payment.repository.PremiumPaymentRepository;
import com.spendsmart.payment.service.RazorpayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payment Gateway", description = "Razorpay payment gateway APIs")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {

    private final RazorpayService razorpayService;
    private final PremiumPaymentRepository premiumPaymentRepository;

    @PostMapping("/create-order")
    @Operation(summary = "Create Razorpay order for premium payment")
    public Map<String, Object> createOrder(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Id") String userId) {

        log.info("Creating Razorpay order for user: {} (ID: {})", email, userId);
        return razorpayService.createOrder();
    }

    @PostMapping("/verify")
    @Operation(summary = "Verify Razorpay payment and mark user as premium")
    public PaymentVerifyResponse verifyPayment(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody PaymentVerifyRequest request) {

        log.info("Verifying payment for user: {} (ID: {}), order: {}", email, userId, request.getRazorpayOrderId());

        boolean isValid = razorpayService.verifyPayment(
            request.getRazorpayOrderId(),
            request.getRazorpayPaymentId(),
            request.getRazorpaySignature()
        );

        if (isValid) {
            try {
                PremiumPayment premiumPayment = premiumPaymentRepository.findByUserEmail(email)
                    .orElse(new PremiumPayment());

                premiumPayment.setUserEmail(email);
                premiumPayment.setIsPremium(true);
                premiumPayment.setRazorpayOrderId(request.getRazorpayOrderId());
                premiumPayment.setRazorpayPaymentId(request.getRazorpayPaymentId());
                premiumPayment.setUpdatedAt(LocalDateTime.now());

                if (premiumPayment.getId() == null) {
                    premiumPayment.setCreatedAt(LocalDateTime.now());
                }

                premiumPaymentRepository.save(premiumPayment);
                log.info("Premium set TRUE for user: {}", email);
                return new PaymentVerifyResponse(true, "Payment verified successfully. User is now premium.");
            } catch (Exception e) {
                log.error("Error marking user as premium: {}", e.getMessage());
                return new PaymentVerifyResponse(false, "Payment verified but failed to update premium status.");
            }
        } else {
            log.warn("Payment verification failed for user: {}", email);
            return new PaymentVerifyResponse(false, "Payment verification failed.");
        }
    }

    @GetMapping("/premium-status")
    @Operation(summary = "Check if user has premium status")
    public Map<String, Boolean> getPremiumStatus(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Id") String userId) {

        log.info("Checking premium status for user: {} (ID: {})", email, userId);
        PremiumPayment payment = premiumPaymentRepository.findByUserEmail(email).orElse(null);
        boolean isPremium = payment != null && Boolean.TRUE.equals(payment.getIsPremium());
        return Map.of("isPremium", isPremium);
    }

    @PostMapping("/cancel-premium")
    @Operation(summary = "Cancel premium subscription")
    public Map<String, String> cancelPremium(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Id") String userId) {

        log.info("Cancelling premium for user: {} (ID: {})", email, userId);
        
        PremiumPayment payment = premiumPaymentRepository.findByUserEmail(email)
            .orElseThrow(() -> new RuntimeException("No premium subscription found for user"));
        
        payment.setIsPremium(false);
        payment.setUpdatedAt(LocalDateTime.now());
        premiumPaymentRepository.save(payment);
        
        log.info("Premium cancelled for user: {}", email);
        return Map.of("message", "Premium cancelled successfully");
    }
}

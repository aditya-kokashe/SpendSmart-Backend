package com.spendsmart.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentVerifyRequest {
    
    @NotBlank(message = "Razorpay order ID is required")
    @Size(min = 1, max = 100, message = "Razorpay order ID cannot exceed 100 characters")
    @Pattern(regexp = "^order_[a-zA-Z0-9]{14,20}$", message = "Invalid Razorpay order ID format")
    private String razorpayOrderId;

    @NotBlank(message = "Razorpay payment ID is required")
    @Size(min = 1, max = 100, message = "Razorpay payment ID cannot exceed 100 characters")
    @Pattern(regexp = "^pay_[a-zA-Z0-9]{14,20}$", message = "Invalid Razorpay payment ID format")
    private String razorpayPaymentId;

    @NotBlank(message = "Razorpay signature is required")
    @Size(min = 1, max = 200, message = "Razorpay signature cannot exceed 200 characters")
    @Pattern(regexp = "^[a-f0-9]{64}$", message = "Invalid Razorpay signature format")
    private String razorpaySignature;
}

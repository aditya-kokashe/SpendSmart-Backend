package com.spendsmart.auth.controller;

import com.spendsmart.auth.dto.*;
import com.spendsmart.auth.entity.User;
import com.spendsmart.auth.repository.UserRepository;
import com.spendsmart.auth.service.AuthService;
import com.spendsmart.auth.service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final EmailService emailService;
    private final UserRepository userRepository;

    private void validateAdminRole(String role) {
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("Access Denied: ADMIN role required");
        }
    }

    @PostMapping("/register")
    public AuthResponse register(@RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/verify-otp")
    public AuthResponse verifyOtp(@RequestBody OtpVerifyRequest request) {
        return authService.verifyOtp(request);
    }

    @PostMapping("/resend-otp")
    public String resendOtp(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        authService.resendOtp(email);
        return "OTP resent successfully";
    }

    @Value("${ADMIN_EMAIL}")
    private String adminEmail;

    @GetMapping("/test-email")
    public String testEmail() {
        try {
            emailService.sendEmail(
                    adminEmail,
                    "Test Email",
                    "This is a test email from SpendSmart Auth Service");

            return "Test email sent successfully";

        } catch (Exception e) {
            return "Failed to send test email: " + e.getMessage();
        }
    }

    // ==================== ADMIN ENDPOINTS ====================

    @GetMapping("/admin/users")
    @Operation(summary = "Get all users (admin only)")
    @SecurityRequirement(name = "bearerAuth")
    public List<UserDTO> getAllUsers(
            @Parameter(description = "User email from JWT token") @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token") @RequestHeader(value = "X-User-Role", required = false) String role) {

        validateAdminRole(role);
        return userRepository.findAll().stream()
                .map(this::convertToUserDTO)
                .collect(Collectors.toList());
    }

    @PutMapping("/admin/users/{id}/status")
    @Operation(summary = "Update user status (admin only)")
    @SecurityRequirement(name = "bearerAuth")
    public void updateUserStatus(
            @PathVariable Long id,
            @RequestBody String status,
            @Parameter(description = "User email from JWT token") @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token") @RequestHeader(value = "X-User-Role", required = false) String role) {

        validateAdminRole(role);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if ("ACTIVE".equalsIgnoreCase(status) || "INACTIVE".equalsIgnoreCase(status)) {
            user.setIsActive("ACTIVE".equalsIgnoreCase(status));
            userRepository.save(user);
        } else {
            throw new RuntimeException("Invalid status. Use ACTIVE or INACTIVE");
        }
    }

    @DeleteMapping("/admin/users/{id}")
    @Operation(summary = "Delete user (admin only)")
    @SecurityRequirement(name = "bearerAuth")
    public void deleteUser(
            @PathVariable Long id,
            @Parameter(description = "User email from JWT token") @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token") @RequestHeader(value = "X-User-Role", required = false) String role) {

        validateAdminRole(role);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        userRepository.delete(user);
    }

    private UserDTO convertToUserDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setName(user.getName());
        dto.setRole(user.getRole());
        dto.setStatus(user.getIsActive() != null && user.getIsActive() ? "ACTIVE" : "INACTIVE");
        return dto;
    }
}
package com.spendsmart.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spendsmart.auth.dto.*;
import com.spendsmart.auth.entity.User;
import com.spendsmart.auth.repository.UserRepository;
import com.spendsmart.auth.service.AuthService;
import com.spendsmart.auth.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private EmailService emailService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private com.spendsmart.auth.security.JwtUtil jwtUtil;

    @Autowired
    private ObjectMapper objectMapper;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private AuthResponse authResponse;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setName("Test User");
        registerRequest.setEmail("test@example.com");
        registerRequest.setPassword("password123");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("test@example.com");
        loginRequest.setPassword("password123");

        authResponse = new AuthResponse("token", "test@example.com", "Test User", "USER", "SUCCESS", "Message");
    }

    @Test
    void register_ShouldReturnAuthResponse() throws Exception {
        when(authService.register(any(RegisterRequest.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test
    void login_ShouldReturnAuthResponse() throws Exception {
        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token"));
    }

    @Test
    void verifyOtp_ShouldReturnAuthResponse() throws Exception {
        OtpVerifyRequest otpRequest = new OtpVerifyRequest();
        otpRequest.setEmail("test@example.com");
        otpRequest.setOtp("123456");

        when(authService.verifyOtp(any(OtpVerifyRequest.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(otpRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void resendOtp_ShouldReturnSuccessMessage() throws Exception {
        doNothing().when(authService).resendOtp(anyString());

        mockMvc.perform(post("/api/auth/resend-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "test@example.com"))))
                .andExpect(status().isOk())
                .andExpect(content().string("OTP resent successfully"));
    }

    @Test
    void testEmail_ShouldReturnSuccess() throws Exception {
        doNothing().when(emailService).sendEmail(anyString(), anyString(), anyString());

        mockMvc.perform(get("/api/auth/test-email"))
                .andExpect(status().isOk())
                .andExpect(content().string("Test email sent successfully"));
    }

    @Test
    void testEmail_ShouldReturnErrorOnFailure() throws Exception {
        doThrow(new RuntimeException("Email failure")).when(emailService).sendEmail(anyString(), anyString(), anyString());

        mockMvc.perform(get("/api/auth/test-email"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Failed to send test email")));
    }

    @Test
    void getAllUsers_AsAdmin_ShouldReturnList() throws Exception {
        User user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");
        user.setIsActive(true);

        when(userRepository.findAll()).thenReturn(Collections.singletonList(user));

        mockMvc.perform(get("/api/auth/admin/users")
                .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("user@example.com"));
    }

    @Test
    void getAllUsers_AsUser_ShouldReturnError() throws Exception {
        mockMvc.perform(get("/api/auth/admin/users")
                .header("X-User-Role", "USER"))
                .andExpect(status().isBadRequest()); // Handled by GlobalExceptionHandler as RuntimeException
    }

    @Test
    void updateUserStatus_AsAdmin_ShouldSucceed() throws Exception {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        mockMvc.perform(put("/api/auth/admin/users/1/status")
                .header("X-User-Role", "ADMIN")
                .content("ACTIVE"))
                .andExpect(status().isOk());

        verify(userRepository).save(any(User.class));
    }

    @Test
    void updateUserStatus_InvalidStatus_ShouldFail() throws Exception {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        mockMvc.perform(put("/api/auth/admin/users/1/status")
                .header("X-User-Role", "ADMIN")
                .content("INVALID"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteUser_AsAdmin_ShouldSucceed() throws Exception {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        mockMvc.perform(delete("/api/auth/admin/users/1")
                .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());

        verify(userRepository).delete(any(User.class));
    }

    @Test
    void deleteUser_NotFound_ShouldFail() throws Exception {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        mockMvc.perform(delete("/api/auth/admin/users/1")
                .header("X-User-Role", "ADMIN"))
                .andExpect(status().isBadRequest());
    }
}

package com.spendsmart.auth.service;

import com.spendsmart.auth.client.NotificationClient;
import com.spendsmart.auth.dto.AuthResponse;
import com.spendsmart.auth.dto.LoginRequest;
import com.spendsmart.auth.dto.OtpVerifyRequest;
import com.spendsmart.auth.dto.RegisterRequest;
import com.spendsmart.auth.entity.User;
import com.spendsmart.auth.repository.UserRepository;
import com.spendsmart.auth.security.JwtUtil;
import com.spendsmart.auth.service.EmailService;
import com.spendsmart.auth.service.OtpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private NotificationClient notificationClient;
    @Mock private EmailService emailService;
    @Mock private OtpService otpService;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest validRegisterRequest;
    private LoginRequest validLoginRequest;
    private OtpVerifyRequest validOtpRequest;
    private User testUser;

    @BeforeEach
    void setUp() {
        validRegisterRequest = new RegisterRequest();
        validRegisterRequest.setName("Test User");
        validRegisterRequest.setEmail("test@example.com");
        validRegisterRequest.setPassword("password123");

        validLoginRequest = new LoginRequest();
        validLoginRequest.setEmail("test@example.com");
        validLoginRequest.setPassword("password123");

        validOtpRequest = new OtpVerifyRequest();
        validOtpRequest.setEmail("test@example.com");
        validOtpRequest.setOtp("123456");

        testUser = new User();
        testUser.setId(1L);
        testUser.setName("Test User");
        testUser.setEmail("test@example.com");
        testUser.setPassword("encodedPassword");
        testUser.setRole("USER");
        testUser.setProvider("LOCAL");
        testUser.setIsVerified(false);
        testUser.setIsActive(true);
    }

    // ================== register Tests ==================

    @Test
    void givenValidUser_whenRegister_thenSuccess() {
        when(userRepository.findByEmail(validRegisterRequest.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(validRegisterRequest.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        doNothing().when(otpService).createAndSendOtp(anyString(), anyString());

        AuthResponse response = authService.register(validRegisterRequest);

        assertThat(response.getToken()).isNull();
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getStatus()).isEqualTo("OTP_REQUIRED");
        assertThat(response.getMessage()).isEqualTo("OTP sent to your email for verification");
        verify(userRepository).save(any(User.class));
        verify(emailService).sendEmail(anyString(), anyString(), anyString());
        verify(notificationClient).createNotification(anyString(), any());
        verify(otpService).createAndSendOtp(anyString(), anyString());
    }

    @Test
    void givenDuplicateEmail_whenRegister_thenThrowException() {
        when(userRepository.findByEmail(validRegisterRequest.getEmail())).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> authService.register(validRegisterRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("User already exists");

        verify(userRepository, never()).save(any(User.class));
        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void givenNullName_whenRegister_thenThrowException() {
        RegisterRequest requestWithNullName = new RegisterRequest();
        requestWithNullName.setName(null);
        requestWithNullName.setEmail("test@example.com");
        requestWithNullName.setPassword("password123");

        assertThatThrownBy(() -> authService.register(requestWithNullName))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Name is required");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void givenEmptyName_whenRegister_thenThrowException() {
        RegisterRequest requestWithEmptyName = new RegisterRequest();
        requestWithEmptyName.setName("   ");
        requestWithEmptyName.setEmail("test@example.com");
        requestWithEmptyName.setPassword("password123");

        assertThatThrownBy(() -> authService.register(requestWithEmptyName))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Name is required");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void givenEmailServiceFailure_whenRegister_thenStillSucceed() {
        when(userRepository.findByEmail(validRegisterRequest.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(validRegisterRequest.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        doNothing().when(otpService).createAndSendOtp(anyString(), anyString());
        doThrow(new RuntimeException("Email service failed")).when(emailService).sendEmail(anyString(), anyString(), anyString());

        AuthResponse response = authService.register(validRegisterRequest);

        assertThat(response.getStatus()).isEqualTo("OTP_REQUIRED");
        verify(userRepository).save(any(User.class));
        verify(notificationClient).createNotification(anyString(), any());
        verify(otpService).createAndSendOtp(anyString(), anyString());
    }

    @Test
    void givenNotificationClientFailure_whenRegister_thenStillSucceed() {
        when(userRepository.findByEmail(validRegisterRequest.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(validRegisterRequest.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        doNothing().when(otpService).createAndSendOtp(anyString(), anyString());
        doThrow(new RuntimeException("Notification service failed")).when(notificationClient).createNotification(anyString(), any());

        AuthResponse response = authService.register(validRegisterRequest);

        assertThat(response.getStatus()).isEqualTo("OTP_REQUIRED");
        verify(userRepository).save(any(User.class));
        verify(emailService).sendEmail(anyString(), anyString(), anyString());
        verify(otpService).createAndSendOtp(anyString(), anyString());
    }

    @Test
    void givenOtpServiceFailure_whenRegister_thenStillSucceed() {
        when(userRepository.findByEmail(validRegisterRequest.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(validRegisterRequest.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        doThrow(new RuntimeException("OTP service failed")).when(otpService).createAndSendOtp(anyString(), anyString());

        AuthResponse response = authService.register(validRegisterRequest);

        assertThat(response.getStatus()).isEqualTo("OTP_REQUIRED");
        verify(userRepository).save(any(User.class));
        verify(emailService).sendEmail(anyString(), anyString(), anyString());
        verify(notificationClient).createNotification(anyString(), any());
    }

    // ================== login Tests ==================

    @Test
    void givenValidCredentials_whenLogin_thenReturnToken() {
        when(userRepository.findByEmail(validLoginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(validLoginRequest.getPassword(), testUser.getPassword())).thenReturn(true);
        when(jwtUtil.generateToken(testUser.getEmail(), testUser.getRole(), testUser.getName(), testUser.getId())).thenReturn("jwt-token");

        AuthResponse response = authService.login(validLoginRequest);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getName()).isEqualTo("Test User");
        assertThat(response.getRole()).isEqualTo("USER");
        assertThat(response.getStatus()).isEqualTo("SUCCESS");
        assertThat(response.getMessage()).isEqualTo("Login successful");
        verify(emailService).sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void givenInvalidEmail_whenLogin_thenThrowException() {
        when(userRepository.findByEmail(validLoginRequest.getEmail())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(validLoginRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("User not found");

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtUtil, never()).generateToken(anyString(), anyString(), anyString(), any());
    }

    @Test
    void givenWrongPassword_whenLogin_thenThrowException() {
        when(userRepository.findByEmail(validLoginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(validLoginRequest.getPassword(), testUser.getPassword())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(validLoginRequest))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Invalid password");

        verify(jwtUtil, never()).generateToken(anyString(), anyString(), anyString(), any());
    }

    @Test
    void givenInactiveUser_whenLogin_thenThrowException() {
        testUser.setIsActive(false);
        when(userRepository.findByEmail(validLoginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(validLoginRequest.getPassword(), testUser.getPassword())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(validLoginRequest))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Account is deactivated");

        verify(jwtUtil, never()).generateToken(anyString(), anyString(), anyString(), any());
    }

    @Test
    void givenEmailServiceFailure_whenLogin_thenStillSucceed() {
        when(userRepository.findByEmail(validLoginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(validLoginRequest.getPassword(), testUser.getPassword())).thenReturn(true);
        when(jwtUtil.generateToken(testUser.getEmail(), testUser.getRole(), testUser.getName(), testUser.getId())).thenReturn("jwt-token");
        doThrow(new RuntimeException("Email service failed")).when(emailService).sendEmail(anyString(), anyString(), anyString());

        AuthResponse response = authService.login(validLoginRequest);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getStatus()).isEqualTo("SUCCESS");
    }

    // ================== verifyOtp Tests ==================

    @Test
    void givenValidOtp_whenVerifyOtp_thenReturnToken() {
        when(userRepository.findByEmail(validOtpRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(otpService.validateOtp(validOtpRequest.getEmail(), validOtpRequest.getOtp())).thenReturn(true);
        when(jwtUtil.generateToken(testUser.getEmail(), testUser.getRole(), testUser.getName(), testUser.getId())).thenReturn("jwt-token");

        AuthResponse response = authService.verifyOtp(validOtpRequest);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getName()).isEqualTo("Test User");
        assertThat(response.getRole()).isEqualTo("USER");
        assertThat(response.getStatus()).isEqualTo("SUCCESS");
        assertThat(response.getMessage()).isEqualTo("Email verified successfully");
        assertThat(testUser.getIsVerified()).isTrue();
        verify(userRepository).save(testUser);
    }

    @Test
    void givenInvalidOtp_whenVerifyOtp_thenThrowException() {
        when(userRepository.findByEmail(validOtpRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(otpService.validateOtp(validOtpRequest.getEmail(), validOtpRequest.getOtp())).thenReturn(false);

        assertThatThrownBy(() -> authService.verifyOtp(validOtpRequest))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Invalid or expired OTP");

        verify(jwtUtil, never()).generateToken(anyString(), anyString(), anyString(), any());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void givenNonExistentUser_whenVerifyOtp_thenThrowException() {
        when(userRepository.findByEmail(validOtpRequest.getEmail())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.verifyOtp(validOtpRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("User not found");

        verify(otpService, never()).validateOtp(anyString(), anyString());
        verify(jwtUtil, never()).generateToken(anyString(), anyString(), anyString(), any());
        verify(userRepository, never()).save(any(User.class));
    }

    // ================== resendOtp Tests ==================

    @Test
    void givenValidEmail_whenResendOtp_thenSuccess() {
        when(userRepository.findByEmail(validOtpRequest.getEmail())).thenReturn(Optional.of(testUser));

        authService.resendOtp(validOtpRequest.getEmail());

        verify(otpService).resendOtp(validOtpRequest.getEmail());
    }

    @Test
    void givenNonExistentEmail_whenResendOtp_thenThrowException() {
        when(userRepository.findByEmail(validOtpRequest.getEmail())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.resendOtp(validOtpRequest.getEmail()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("User not found");

        verify(otpService, never()).resendOtp(anyString());
    }

    
    @Test
    void givenUserWithEmptyName_whenLogin_thenUseDefaultName() {
        testUser.setName(null);
        when(userRepository.findByEmail(validLoginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(validLoginRequest.getPassword(), testUser.getPassword())).thenReturn(true);
        when(jwtUtil.generateToken(testUser.getEmail(), testUser.getRole(), testUser.getName(), testUser.getId())).thenReturn("jwt-token");

        AuthResponse response = authService.login(validLoginRequest);

        assertThat(response.getName()).isEqualTo("User");
    }

    @Test
    void givenUserWithNullName_whenVerifyOtp_thenUseDefaultName() {
        testUser.setName(null);
        when(userRepository.findByEmail(validOtpRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(otpService.validateOtp(validOtpRequest.getEmail(), validOtpRequest.getOtp())).thenReturn(true);
        when(jwtUtil.generateToken(testUser.getEmail(), testUser.getRole(), testUser.getName(), testUser.getId())).thenReturn("jwt-token");

        AuthResponse response = authService.verifyOtp(validOtpRequest);

        assertThat(response.getName()).isEqualTo("User");
    }
}

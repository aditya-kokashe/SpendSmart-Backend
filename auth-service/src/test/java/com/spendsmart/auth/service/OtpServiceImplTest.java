package com.spendsmart.auth.service;

import com.spendsmart.auth.entity.OtpVerification;
import com.spendsmart.auth.repository.OtpRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceImplTest {

    @Mock
    private OtpRepository otpRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private OtpServiceImpl otpService;

    private String email = "test@example.com";
    private String plainOtp = "123456";
    private String hashedOtp = "hashedOtp";

    @BeforeEach
    void setUp() {
    }

    @Test
    void generateOtp_ShouldReturnSixDigitString() {
        String otp = otpService.generateOtp();
        assertThat(otp).hasSize(6);
        assertThat(otp).containsOnlyDigits();
    }

    @Test
    void createAndSendOtp_ShouldSaveAndSendEmail() {
        when(passwordEncoder.encode(anyString())).thenReturn(hashedOtp);
        doNothing().when(emailService).sendEmail(anyString(), anyString(), anyString());

        otpService.createAndSendOtp(email, "REGISTRATION");

        verify(otpRepository).deleteByEmail(email);
        verify(otpRepository).save(any(OtpVerification.class));
        verify(emailService).sendEmail(eq(email), anyString(), anyString());
    }

    @Test
    void createAndSendOtp_EmailFailure_ShouldThrowException() {
        when(passwordEncoder.encode(anyString())).thenReturn(hashedOtp);
        doThrow(new RuntimeException("Email failure")).when(emailService).sendEmail(anyString(), anyString(), anyString());

        assertThatThrownBy(() -> otpService.createAndSendOtp(email, "REGISTRATION"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Failed to send OTP email");
    }

    @Test
    void validateOtp_ValidOtp_ShouldReturnTrue() {
        OtpVerification otpVerification = new OtpVerification();
        otpVerification.setEmail(email);
        otpVerification.setOtp(hashedOtp);
        otpVerification.setExpiryTime(LocalDateTime.now().plusMinutes(5));
        otpVerification.setAttempts(0);
        otpVerification.setVerified(false);

        when(otpRepository.findByEmailAndVerifiedFalse(email)).thenReturn(Optional.of(otpVerification));
        when(passwordEncoder.matches(plainOtp, hashedOtp)).thenReturn(true);

        boolean result = otpService.validateOtp(email, plainOtp);

        assertThat(result).isTrue();
        assertThat(otpVerification.getVerified()).isTrue();
        verify(otpRepository).save(otpVerification);
    }

    @Test
    void validateOtp_ExpiredOtp_ShouldReturnFalseAndDelete() {
        OtpVerification otpVerification = new OtpVerification();
        otpVerification.setExpiryTime(LocalDateTime.now().minusMinutes(1));

        when(otpRepository.findByEmailAndVerifiedFalse(email)).thenReturn(Optional.of(otpVerification));

        boolean result = otpService.validateOtp(email, plainOtp);

        assertThat(result).isFalse();
        verify(otpRepository).delete(otpVerification);
    }

    @Test
    void validateOtp_MaxAttemptsReached_ShouldReturnFalseAndDelete() {
        OtpVerification otpVerification = new OtpVerification();
        otpVerification.setExpiryTime(LocalDateTime.now().plusMinutes(5));
        otpVerification.setAttempts(5);

        when(otpRepository.findByEmailAndVerifiedFalse(email)).thenReturn(Optional.of(otpVerification));

        boolean result = otpService.validateOtp(email, plainOtp);

        assertThat(result).isFalse();
        verify(otpRepository).delete(otpVerification);
    }

    @Test
    void validateOtp_InvalidOtp_ShouldIncrementAttemptsAndReturnFalse() {
        OtpVerification otpVerification = new OtpVerification();
        otpVerification.setEmail(email);
        otpVerification.setOtp(hashedOtp);
        otpVerification.setExpiryTime(LocalDateTime.now().plusMinutes(5));
        otpVerification.setAttempts(0);

        when(otpRepository.findByEmailAndVerifiedFalse(email)).thenReturn(Optional.of(otpVerification));
        when(passwordEncoder.matches(plainOtp, hashedOtp)).thenReturn(false);

        boolean result = otpService.validateOtp(email, plainOtp);

        assertThat(result).isFalse();
        assertThat(otpVerification.getAttempts()).isEqualTo(1);
        verify(otpRepository).save(otpVerification);
    }

    @Test
    void validateOtp_NoOtpFound_ShouldReturnFalse() {
        when(otpRepository.findByEmailAndVerifiedFalse(email)).thenReturn(Optional.empty());

        boolean result = otpService.validateOtp(email, plainOtp);

        assertThat(result).isFalse();
    }

    @Test
    void resendOtp_ShouldCallCreateAndSend() {
        when(passwordEncoder.encode(anyString())).thenReturn(hashedOtp);
        otpService.resendOtp(email);
        verify(otpRepository).deleteByEmail(email);
        verify(otpRepository).save(any(OtpVerification.class));
    }
}

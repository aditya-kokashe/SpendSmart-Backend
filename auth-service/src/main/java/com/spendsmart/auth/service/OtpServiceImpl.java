package com.spendsmart.auth.service;

import com.spendsmart.auth.entity.OtpVerification;
import com.spendsmart.auth.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpServiceImpl implements OtpService {

    private final OtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    private static final int OTP_LENGTH = 6;
    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 5;

    @Override
    public String generateOtp() {
        //SecureRandom is cryptographically secure and not predictable
        SecureRandom random = new SecureRandom();
        StringBuilder otp = new StringBuilder();
        for (int i = 0; i < OTP_LENGTH; i++) {
            otp.append(random.nextInt(10));     //OTP CREATION
        }
        return otp.toString();
    }

    
    @Override
    public String hashOtp(String otp) {
        return passwordEncoder.encode(otp);     //BCrypt Safe
    }


    @Override
    public void createAndSendOtp(String email, String purpose) {
        //Delete any existing unverified OTP for this email
        otpRepository.deleteByEmail(email);

        String plainOtp = generateOtp();
        String hashedOtp = hashOtp(plainOtp);

        //CREATE OTP ENTITY
        OtpVerification otpVerification = new OtpVerification();
        otpVerification.setEmail(email);
        otpVerification.setOtp(hashedOtp);
        otpVerification.setExpiryTime(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        otpVerification.setAttempts(0);
        otpVerification.setVerified(false);
        otpVerification.setCreatedAt(LocalDateTime.now());

        otpRepository.save(otpVerification);    //OTP now stored in DB

        // Send OTP email
        String subject = "Your OTP Code";
        String message = String.format("Your OTP is: %s. It will expire in %d minutes.", plainOtp, OTP_EXPIRY_MINUTES);
        
        try {

            //SEND EMAIL
            emailService.sendEmail(email, subject, message);

            log.info("OTP sent successfully to: {}", email);
        } catch (Exception e) {
            log.error("Failed to send OTP email to: {}", email, e);
            throw new RuntimeException("Failed to send OTP email");
        }
    }


    @Override
    public boolean verifyOtp(String plainOtp, String hashedOtp) {
        return passwordEncoder.matches(plainOtp, hashedOtp);    //OTP COMPARISON
    }


    @Override
    public boolean validateOtp(String email, String plainOtp) {

        //FIND ACTIVE OTP ; Gets unverified OTP only
        Optional<OtpVerification> otpOpt = otpRepository.findByEmailAndVerifiedFalse(email);
        
        if (otpOpt.isEmpty()) {
            log.warn("No valid OTP found for email: {}", email);
            return false;
        }

        OtpVerification otpVerification = otpOpt.get();

        //Check if expired
        if (LocalDateTime.now().isAfter(otpVerification.getExpiryTime())) {
            log.warn("OTP expired for email: {}", email);
            otpRepository.delete(otpVerification);
            return false;
        }

        //Check max attempts ; Protection against brute-force guessing
        if (otpVerification.getAttempts() >= MAX_ATTEMPTS) {
            log.warn("Max attempts reached for email: {}", email);
            otpRepository.delete(otpVerification);
            return false;
        }

        //Verify OTP Method
        if (verifyOtp(plainOtp, otpVerification.getOtp())) {
            otpVerification.setVerified(true);
            otpRepository.save(otpVerification);
            log.info("OTP verified successfully for email: {}", email);
            return true;
        } else {
            otpVerification.setAttempts(otpVerification.getAttempts() + 1);
            otpRepository.save(otpVerification);
            log.warn("Invalid OTP attempt for email: {}, attempts: {}", email, otpVerification.getAttempts());
            return false;
        }
    }

    @Override
    public void resendOtp(String email) {
        createAndSendOtp(email, "RESEND");
    }
}

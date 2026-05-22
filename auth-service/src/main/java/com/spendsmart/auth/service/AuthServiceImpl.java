package com.spendsmart.auth.service;

import com.spendsmart.auth.client.NotificationClient;
import com.spendsmart.auth.dto.*;
import com.spendsmart.auth.entity.User;
import com.spendsmart.auth.repository.UserRepository;
import com.spendsmart.auth.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final NotificationClient notificationClient;
    private final EmailService emailService;
    private final OtpService otpService;

    @Override
    public AuthResponse register(RegisterRequest request) {

        //CHECK EXISTING USER
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("User already exists");
        }

        //Validate name
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new RuntimeException("Name is required");
        }

        //CREATE Temporary USER OBJECT; not in DB yet
        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword())); // PASSWORD ENCODING
        user.setRole("USER");
        user.setProvider("LOCAL");
        user.setIsVerified(false); // Not verified yet
        user.setIsActive(true);

        //Save to database
        userRepository.save(user);

        log.info("Triggering email after registration for: {}", user.getEmail());

        //Send email to admin about new user registration
        try {
            String adminEmail = System.getenv("ADMIN_EMAIL");
            if (adminEmail == null || adminEmail.isEmpty()) {
                adminEmail = "adityakokashe007@gmail.com"; // fallback
            }
            log.info("Sending registration email to admin: {}", adminEmail);

            String emailSubject = "New User Registered";
            String emailMessage = "User registered: " + user.getEmail();

            emailService.sendEmail(adminEmail, emailSubject, emailMessage);
            log.info("Registration email sent successfully");
        } catch (Exception e) {
            //Log error but don't break registration
            log.error("Failed to send registration email", e);
        }

        //Send notification to admin about new user registration
        try {
            String adminEmail = System.getenv("ADMIN_EMAIL");
            if (adminEmail == null || adminEmail.isEmpty()) {
                adminEmail = "adityakokashe007@gmail.com"; // fallback
            }
            log.info("Sending registration notification to admin: {}", adminEmail);

            NotificationRequest notificationRequest = new NotificationRequest();
            notificationRequest.setTitle("New User Registered");
            notificationRequest.setMessage("User registered: " + user.getEmail());
            notificationRequest.setType("INFO");
            notificationRequest.setCategory("SYSTEM");
            notificationRequest.setIsRead(false);

            notificationClient.createNotification(adminEmail, notificationRequest);
            log.info("Registration notification sent successfully");
        } catch (Exception e) {
            //Log error but don't break registration
            log.error("Failed to send registration notification", e);
        }

        //Send OTP to user for email verification
        try {
            otpService.createAndSendOtp(user.getEmail(), "REGISTRATION");
            log.info("OTP sent to user for registration: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Failed to send OTP for registration", e);
            //Don't break registration if OTP fails
        }

        //Return OTP_REQUIRED status instead of JWT
        String displayName = user.getName() != null ? user.getName() : "User";
        return new AuthResponse(null, user.getEmail(), displayName, user.getRole(), "OTP_REQUIRED",
                "OTP sent to your email for verification");
    }

    @Override
    public AuthResponse login(LoginRequest request) {

        //Find user by email
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        //Compare passwords
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new SecurityException("Invalid password");
        }

        //Check if user is active
        if (user.getIsActive() != null && !user.getIsActive()) {
            throw new SecurityException("Account is deactivated");
        }

        //Generate JWT token immediately
        String token = jwtUtil.generateToken(
            user.getEmail(), 
            user.getRole(), 
            user.getName(), 
            user.getId()
        );

        //Send login success email
        try {
            emailService.sendEmail(user.getEmail(), "Login Successful",
                    "You have successfully logged in to SpendSmart");
            log.info("Login success email sent to: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Failed to send login success email", e);
        }

        //Return JWT with SUCCESS status
        String displayName = user.getName() != null ? user.getName() : "User";
        return new AuthResponse(
            token,
            user.getEmail(),
            displayName,
            user.getRole(), 
            "SUCCESS", 
            "Login successful"
        );
    }

    @Override
    public AuthResponse verifyOtp(OtpVerifyRequest request) {

        //Find user
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        //Validate OTP
        if (!otpService.validateOtp(request.getEmail(), request.getOtp())) {
            throw new SecurityException("Invalid or expired OTP");
        }

        //Mark user as verified
        user.setIsVerified(true);
        userRepository.save(user);


        //Generate JWT token
        String token = jwtUtil.generateToken(
            user.getEmail(), 
            user.getRole(), 
            user.getName(), 
            user.getId()
        );

        //Return JWT
        String displayName = user.getName() != null ? user.getName() : "User";


        return new AuthResponse(token, 
            user.getEmail(), 
            displayName, 
            user.getRole(), 
            "SUCCESS",
            "Email verified successfully"
        );
    }

    @Override
    public void resendOtp(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        otpService.resendOtp(email);
        log.info("OTP resent to: {}", email);
    }
}
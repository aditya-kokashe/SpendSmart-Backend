package com.spendsmart.auth.service;

public interface OtpService {
    String generateOtp();
    String hashOtp(String otp);
    boolean verifyOtp(String plainOtp, String hashedOtp);
    void createAndSendOtp(String email, String purpose);
    boolean validateOtp(String email, String plainOtp);
    void resendOtp(String email);
}

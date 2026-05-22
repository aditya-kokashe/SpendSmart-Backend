package com.spendsmart.auth.service;

import com.spendsmart.auth.dto.*;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse verifyOtp(OtpVerifyRequest request);

    void resendOtp(String email);
}
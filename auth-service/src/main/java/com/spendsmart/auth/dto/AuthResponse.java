package com.spendsmart.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    //Returns authentication result to frontend

    private String token;       //JWT token
    private String email;       //User email
    private String name;        //User name
    private String role;        //USER, ADMIN
    private String status;      //SUCCESS, OTP_REQUIRED
    private String message;     //Success/error message
}
package com.spendsmart.auth.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "otp_verifications")
public class OtpVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String email;
    @Column(nullable = false)
    private String otp;                 // Hashed OTP
    @Column(nullable = false)
    private LocalDateTime expiryTime;
    @Column(nullable = false)
    private Integer attempts = 0;
    @Column(nullable = false)
    private Boolean verified = false;
    @Column(nullable = false)
    private LocalDateTime createdAt;
}

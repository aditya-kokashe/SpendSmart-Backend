package com.spendsmart.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.Key;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private String secret = "this_is_a_very_long_secret_key_for_jwt_purposes_that_is_at_least_256_bits_long_123456789";
    private Key signingKey;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", secret);
        signingKey = Keys.hmacShaKeyFor(secret.getBytes());
    }

    @Test
    void validateToken_ValidToken_ReturnsTrue() {
        String token = Jwts.builder()
                .setSubject("test@example.com")
                .signWith(signingKey)
                .compact();

        boolean result = jwtUtil.validateToken(token);
        assertThat(result).isTrue();
    }

    @Test
    void validateToken_InvalidToken_ReturnsFalse() {
        boolean result = jwtUtil.validateToken("invalid.token.here");
        assertThat(result).isFalse();
    }

    @Test
    void extractEmail_ValidToken_ReturnsEmail() {
        String token = Jwts.builder()
                .setSubject("test@example.com")
                .signWith(signingKey)
                .compact();

        String email = jwtUtil.extractEmail(token);
        assertThat(email).isEqualTo("test@example.com");
    }

    @Test
    void extractRole_ValidToken_ReturnsRole() {
        String token = Jwts.builder()
                .claim("role", "ADMIN")
                .signWith(signingKey)
                .compact();

        String role = jwtUtil.extractRole(token);
        assertThat(role).isEqualTo("ADMIN");
    }
}

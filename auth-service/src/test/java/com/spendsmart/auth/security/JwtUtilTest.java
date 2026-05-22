package com.spendsmart.auth.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.Key;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class JwtUtilTest {

    @InjectMocks
    private JwtUtil jwtUtil;

    private final String SECRET = "mySecretKeyForTesting12345678901234567890";
    private final long EXPIRATION = 3600000; // 1 hour in milliseconds

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expiration", EXPIRATION);
    }

    // ================== Token Generation Tests ==================

    @Test
    void givenValidEmailAndRole_whenGenerateToken_thenReturnValidToken() {
        String token = jwtUtil.generateToken("test@example.com", "USER");

        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(token.split("\\.").length).isEqualTo(3); // JWT has 3 parts
    }

    @Test
    void givenValidEmailRoleAndName_whenGenerateToken_thenReturnValidToken() {
        String token = jwtUtil.generateToken("test@example.com", "USER", "Test User");

        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(token.split("\\.").length).isEqualTo(3);
    }

    // ================== Email Extraction Tests ==================

    @Test
    void givenValidToken_whenExtractEmail_thenReturnCorrectEmail() {
        String token = jwtUtil.generateToken("test@example.com", "USER", "Test User");

        String extractedEmail = jwtUtil.extractEmail(token);

        assertThat(extractedEmail).isEqualTo("test@example.com");
    }

    // ================== Role Extraction Tests ==================

    @Test
    void givenValidToken_whenExtractRole_thenReturnCorrectRole() {
        String token = jwtUtil.generateToken("test@example.com", "ADMIN", "Test User");

        String extractedRole = jwtUtil.extractRole(token);

        assertThat(extractedRole).isEqualTo("ADMIN");
    }

    // ================== Name Extraction Tests ==================

    @Test
    void givenTokenWithName_whenExtractName_thenReturnCorrectName() {
        String token = jwtUtil.generateToken("test@example.com", "USER", "Test User");

        String extractedName = jwtUtil.extractName(token);

        assertThat(extractedName).isEqualTo("Test User");
    }

    @Test
    void givenTokenWithNullName_whenExtractName_thenReturnNull() {
        String token = jwtUtil.generateToken("test@example.com", "USER", null);

        String extractedName = jwtUtil.extractName(token);

        assertThat(extractedName).isNull();
    }

    // ================== Token Validation Tests ==================

    @Test
    void givenValidToken_whenValidateToken_thenReturnTrue() {
        String token = jwtUtil.generateToken("test@example.com", "USER", "Test User");

        boolean isValid = jwtUtil.validateToken(token);

        assertThat(isValid).isTrue();
    }

    @Test
    void givenExpiredToken_whenValidateToken_thenReturnFalse() {
        // Create token with very short expiration
        JwtUtil shortLivedJwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(shortLivedJwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(shortLivedJwtUtil, "expiration", 1); // 1 millisecond

        String token = shortLivedJwtUtil.generateToken("test@example.com", "USER", "Test User");

        // Wait for token to expire
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        boolean isValid = shortLivedJwtUtil.validateToken(token);

        assertThat(isValid).isFalse();
    }

    @Test
    void givenMalformedToken_whenValidateToken_thenReturnFalse() {
        String malformedToken = "invalid.token.here";

        boolean isValid = jwtUtil.validateToken(malformedToken);

        assertThat(isValid).isFalse();
    }

    @Test
    void givenNullToken_whenValidateToken_thenReturnFalse() {
        boolean isValid = jwtUtil.validateToken(null);

        assertThat(isValid).isFalse();
    }

    @Test
    void givenTokenWithInvalidSignature_whenValidateToken_thenReturnFalse() {
        // Create token with different secret
        JwtUtil otherJwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(otherJwtUtil, "secret", "differentSecretKey12345678901234567890");
        ReflectionTestUtils.setField(otherJwtUtil, "expiration", EXPIRATION);

        String token = otherJwtUtil.generateToken("test@example.com", "USER", "Test User");

        // Try to validate with different secret
        boolean isValid = jwtUtil.validateToken(token);

        assertThat(isValid).isFalse();
    }

    @Test
    void givenTokenGeneratedWithDifferentSecret_whenValidateToken_thenReturnFalse() {
        // Generate token manually with different key
        Key differentKey = Keys.hmacShaKeyFor("differentSecret12345678901234567890".getBytes());
        String token = Jwts.builder()
                .setSubject("test@example.com")
                .claim("role", "USER")
                .claim("name", "Test User")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION))
                .signWith(differentKey)
                .compact();

        boolean isValid = jwtUtil.validateToken(token);

        assertThat(isValid).isFalse();
    }
}

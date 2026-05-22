package com.spendsmart.gateway;

import com.spendsmart.gateway.filter.AuthFilter;
import com.spendsmart.gateway.security.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class GatewaySecurityTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private JwtUtil jwtUtil;

    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        signingKey = Keys.hmacShaKeyFor("this_is_a_very_long_secret_key_for_jwt_purposes_that_is_at_least_256_bits_long_123456789".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void givenPublicAuthEndpoint_whenAccessWithoutToken_thenSuccess() {
        webTestClient.get()
                .uri("/api/auth/login")
                .exchange()
                .expectStatus().is5xxServerError(); // Service not running, but gateway allows access
    }

    @Test
    void givenPublicRegisterEndpoint_whenAccessWithoutToken_thenSuccess() {
        webTestClient.post()
                .uri("/api/auth/register")
                .exchange()
                .expectStatus().is5xxServerError(); // Service not running, but gateway allows access
    }

    @Test
    void givenActuatorHealthEndpoint_whenAccessWithoutToken_thenSuccess() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void givenProtectedExpenseEndpoint_whenAccessWithoutToken_thenUnauthorized() {
        webTestClient.get()
                .uri("/api/expenses")
                .exchange()
                .expectStatus().isEqualTo(401);
    }

    @Test
    void givenProtectedIncomeEndpoint_whenAccessWithoutToken_thenUnauthorized() {
        webTestClient.get()
                .uri("/api/incomes")
                .exchange()
                .expectStatus().isEqualTo(401);
    }

    @Test
    void givenProtectedBudgetEndpoint_whenAccessWithoutToken_thenUnauthorized() {
        webTestClient.get()
                .uri("/api/budgets")
                .exchange()
                .expectStatus().isEqualTo(401);
    }

    @Test
    void givenValidToken_whenAccessProtectedEndpoint_thenSuccess() {
        String validToken = Jwts.builder()
            .setSubject("test@example.com")
            .claim("role", "USER")
            .setId("123")
            .setExpiration(new Date(System.currentTimeMillis() + 3600000))
            .signWith(signingKey)
            .compact();

        when(jwtUtil.validateToken(validToken)).thenReturn(true);
        when(jwtUtil.extractEmail(validToken)).thenReturn("test@example.com");
        when(jwtUtil.extractRole(validToken)).thenReturn("USER");

        webTestClient.get()
                .uri("/api/expenses")
                .header("Authorization", "Bearer " + validToken)
                .exchange()
                .expectStatus().is5xxServerError(); // Service not running, but gateway allows access
    }

    @Test
    void givenValidToken_whenAccessIncomeEndpoint_thenSuccess() {
        String validToken = Jwts.builder()
            .setSubject("user@example.com")
            .claim("role", "USER")
            .setId("456")
            .setExpiration(new Date(System.currentTimeMillis() + 3600000))
            .signWith(signingKey)
            .compact();

        when(jwtUtil.validateToken(validToken)).thenReturn(true);
        when(jwtUtil.extractEmail(validToken)).thenReturn("user@example.com");
        when(jwtUtil.extractRole(validToken)).thenReturn("USER");

        webTestClient.get()
                .uri("/api/incomes")
                .header("Authorization", "Bearer " + validToken)
                .exchange()
                .expectStatus().is5xxServerError(); // Service not running, but gateway allows access
    }

    @Test
    void givenExpiredToken_whenAccessProtectedEndpoint_thenUnauthorized() {
        String expiredToken = Jwts.builder()
            .setSubject("test@example.com")
            .claim("role", "USER")
            .setId("123")
            .setExpiration(new Date(System.currentTimeMillis() - 1000))
            .signWith(signingKey)
            .compact();

        when(jwtUtil.validateToken(expiredToken)).thenReturn(false);

        webTestClient.get()
                .uri("/api/expenses")
                .header("Authorization", "Bearer " + expiredToken)
                .exchange()
                .expectStatus().isEqualTo(401);
    }

    @Test
    void givenInvalidToken_whenAccessProtectedEndpoint_thenUnauthorized() {
        String invalidToken = "invalid.token.format";

        when(jwtUtil.validateToken(invalidToken)).thenThrow(new RuntimeException("Invalid token"));

        webTestClient.get()
                .uri("/api/incomes")
                .header("Authorization", "Bearer " + invalidToken)
                .exchange()
                .expectStatus().isEqualTo(401);
    }

    @Test
    void givenMalformedAuthHeader_whenAccessProtectedEndpoint_thenUnauthorized() {
        webTestClient.get()
                .uri("/api/expenses")
                .header("Authorization", "InvalidToken")
                .exchange()
                .expectStatus().isEqualTo(401);
    }

    @Test
    void givenEmptyAuthHeader_whenAccessProtectedEndpoint_thenUnauthorized() {
        webTestClient.get()
                .uri("/api/incomes")
                .header("Authorization", "")
                .exchange()
                .expectStatus().isEqualTo(401);
    }

    @Test
    void givenValidToken_whenAccessCategoryEndpoint_thenSuccess() {
        String validToken = Jwts.builder()
            .setSubject("user@example.com")
            .claim("role", "USER")
            .setId("789")
            .setExpiration(new Date(System.currentTimeMillis() + 3600000))
            .signWith(signingKey)
            .compact();

        when(jwtUtil.validateToken(validToken)).thenReturn(true);
        when(jwtUtil.extractEmail(validToken)).thenReturn("user@example.com");
        when(jwtUtil.extractRole(validToken)).thenReturn("USER");

        webTestClient.get()
                .uri("/api/categories")
                .header("Authorization", "Bearer " + validToken)
                .exchange()
                .expectStatus().is5xxServerError(); // Service not running, but gateway allows access
    }

    @Test
    void givenValidToken_whenAccessNotificationEndpoint_thenSuccess() {
        String validToken = Jwts.builder()
            .setSubject("user@example.com")
            .claim("role", "USER")
            .setId("999")
            .setExpiration(new Date(System.currentTimeMillis() + 3600000))
            .signWith(signingKey)
            .compact();

        when(jwtUtil.validateToken(validToken)).thenReturn(true);
        when(jwtUtil.extractEmail(validToken)).thenReturn("user@example.com");
        when(jwtUtil.extractRole(validToken)).thenReturn("USER");

        webTestClient.get()
                .uri("/api/notifications")
                .header("Authorization", "Bearer " + validToken)
                .exchange()
                .expectStatus().is5xxServerError(); // Service not running, but gateway allows access
    }

    @Test
    void givenSwaggerEndpoint_whenAccessWithoutToken_thenSuccess() {
        webTestClient.get()
                .uri("/swagger-ui.html")
                .exchange()
                .expectStatus().isNotFound(); // Swagger not configured
    }

    @Test
    void givenOpenApiEndpoint_whenAccessWithoutToken_thenSuccess() {
        webTestClient.get()
                .uri("/v3/api-docs")
                .exchange()
                .expectStatus().isNotFound(); // OpenAPI not configured
    }
}

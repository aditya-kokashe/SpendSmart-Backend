package com.spendsmart.gateway;

import com.spendsmart.gateway.filter.AuthFilter;
import com.spendsmart.gateway.security.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtFilterTest {

    @Mock private JwtUtil jwtUtil;
    @Mock private GatewayFilterChain chain;
    
    @InjectMocks
    private AuthFilter authFilter;

    private ServerWebExchange exchange;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        signingKey = Keys.hmacShaKeyFor("this_is_a_very_long_secret_key_for_jwt_purposes_that_is_at_least_256_bits_long_123456789".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void givenLoginPath_whenFilter_thenProceedWithoutAuth() {
        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.post("/api/auth/login")
                .build()
        );

        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();
    }

    @Test
    void givenRegisterPath_whenFilter_thenProceedWithoutAuth() {
        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.post("/api/auth/register")
                .build()
        );

        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();
    }

    @Test
    void givenActuatorHealthPath_whenFilter_thenProceedWithoutAuth() {
        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/actuator/health")
                .build()
        );

        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();
    }

    @Test
    void givenMissingAuthHeader_whenFilter_thenReturnUnauthorized() {
        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/api/expenses")
                .build()
        );

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void givenInvalidAuthHeader_whenFilter_thenReturnUnauthorized() {
        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/api/expenses")
                .header(HttpHeaders.AUTHORIZATION, "InvalidToken")
                .build()
        );

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void givenExpiredToken_whenFilter_thenReturnUnauthorized() {
        String expiredToken = Jwts.builder()
            .setSubject("test@example.com")
            .claim("role", "USER")
            .setId("123")
            .setExpiration(new Date(System.currentTimeMillis() - 1000))
            .signWith(signingKey)
            .compact();

        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/api/expenses")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                .build()
        );

        when(jwtUtil.validateToken(expiredToken)).thenReturn(false);

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void givenValidToken_whenFilter_thenAddHeadersAndProceed() {
        String validToken = Jwts.builder()
            .setSubject("test@example.com")
            .claim("role", "USER")
            .claim("userId", "123")
            .setExpiration(new Date(System.currentTimeMillis() + 3600000))
            .signWith(signingKey)
            .compact();

        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/api/expenses")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken)
                .build()
        );

        when(jwtUtil.validateToken(validToken)).thenReturn(true);
        when(jwtUtil.extractEmail(validToken)).thenReturn("test@example.com");
        when(jwtUtil.extractRole(validToken)).thenReturn("USER");
        when(jwtUtil.extractUserId(validToken)).thenReturn("123");
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();

        assertThat(exchange.getRequest().getHeaders().getFirst("X-User-Email")).isEqualTo("test@example.com");
        assertThat(exchange.getRequest().getHeaders().getFirst("X-User-Role")).isEqualTo("USER");
        assertThat(exchange.getRequest().getHeaders().getFirst("X-User-Id")).isEqualTo("123");
    }

    @Test
    void givenValidTokenWithoutUserId_whenFilter_thenAddHeadersWithEmptyUserId() {
        String validToken = Jwts.builder()
            .setSubject("test@example.com")
            .claim("role", "USER")
            .setExpiration(new Date(System.currentTimeMillis() + 3600000))
            .signWith(signingKey)
            .compact();

        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/api/expenses")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken)
                .build()
        );

        when(jwtUtil.validateToken(validToken)).thenReturn(true);
        when(jwtUtil.extractEmail(validToken)).thenReturn("test@example.com");
        when(jwtUtil.extractRole(validToken)).thenReturn("USER");
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();

        assertThat(exchange.getRequest().getHeaders().getFirst("X-User-Id")).isEqualTo("");
    }

    @Test
    void givenValidTokenForIncomeService_whenFilter_thenAddHeadersAndProceed() {
        String validToken = Jwts.builder()
            .setSubject("user@example.com")
            .claim("role", "USER")
            .claim("userId", "456")
            .setExpiration(new Date(System.currentTimeMillis() + 3600000))
            .signWith(signingKey)
            .compact();

        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/api/incomes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken)
                .build()
        );

        when(jwtUtil.validateToken(validToken)).thenReturn(true);
        when(jwtUtil.extractEmail(validToken)).thenReturn("user@example.com");
        when(jwtUtil.extractRole(validToken)).thenReturn("USER");
        when(jwtUtil.extractUserId(validToken)).thenReturn("456");
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();

        assertThat(exchange.getRequest().getHeaders().getFirst("X-User-Email")).isEqualTo("user@example.com");
        assertThat(exchange.getRequest().getHeaders().getFirst("X-User-Role")).isEqualTo("USER");
        assertThat(exchange.getRequest().getHeaders().getFirst("X-User-Id")).isEqualTo("456");
    }

    @Test
    void givenTokenParsingError_whenFilter_thenReturnUnauthorized() {
        String malformedToken = "invalid.token.format";

        exchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/api/expenses")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + malformedToken)
                .build()
        );

        when(jwtUtil.validateToken(malformedToken)).thenThrow(new RuntimeException("Invalid token"));

        StepVerifier.create(authFilter.filter(exchange, chain))
            .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void givenFilterOrder_whenGetOrder_thenReturnsCorrectOrder() {
        int order = authFilter.getOrder();
        assertThat(order).isEqualTo(-100);
    }
}

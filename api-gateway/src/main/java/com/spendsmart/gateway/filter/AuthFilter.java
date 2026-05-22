package com.spendsmart.gateway.filter;

import com.spendsmart.gateway.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;


@Component
@Slf4j
@RequiredArgsConstructor
public class AuthFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;
    
    private static final List<String> EXCLUDED_PATHS = List.of(
        "/api/auth/login",
        "/api/auth/register",
        "/api/auth/verify-otp",
        "/api/auth/resend-otp",
        "/actuator/health",
        "/actuator/info",
        "/v3/api-docs/**",
        "/swagger-ui/**",
        "/swagger-ui.html",
        "/swagger-ui/index.html",
        "/api-docs/**"
    );

    //Spring Gateway uses: Spring WebFlux (reactive programming) - non-blocking, asynchronous container
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        //Getting Request Data
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        
        //Public Endpoint Check
        if (isExcludedPath(path)) {
            //Continue request processing
            return chain.filter(exchange);
        }

        //Authorization Header
        String authHeader = request.getHeaders().getFirst("Authorization");
        
        //JWT Format Check
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return handleUnauthorized(exchange, "Missing or invalid Authorization header");
        }

        //Extract Token
        String token = authHeader.substring(7);
        
        try {
            //Token Validation
            if (!jwtUtil.validateToken(token)) {
                return handleUnauthorized(exchange, "Invalid or expired JWT token");
            }
            
            //Extracting Claims
            String userEmail = jwtUtil.extractEmail(token);
            String userRole = jwtUtil.extractRole(token);
            String userId = jwtUtil.extractUserId(token);
            
            //Gateway forwards user info to microservices
            ServerHttpRequest modifiedRequest = request.mutate()    //creates modified copy
                .header("X-User-Email", userEmail)
                .header("X-User-Role", userRole)
                .header("X-User-Id", userId != null ? userId : "")
                .build();
            
                //Forwarding Modified Request
            return chain.filter(exchange.mutate().request(modifiedRequest).build());
            
        } catch (Exception e) {
            return handleUnauthorized(exchange, "Invalid or expired JWT token");
        }
    }

    private boolean isExcludedPath(String path) {
        return EXCLUDED_PATHS.stream().anyMatch(excludedPath -> 
            path.equals(excludedPath) || path.startsWith(excludedPath)
        ) || path.contains("/api/auth") || path.contains("/oauth2/") || path.contains("/login/oauth2/"); 
    }

    //Custom Unauthorized Response
    private Mono<Void> handleUnauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        //Setting Status Code
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json");
        
        //Response Body
        String body = String.format(
            "{\"timestamp\":\"%s\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"%s\",\"path\":\"%s\"}",
            java.time.LocalDateTime.now(),
            message,
            exchange.getRequest().getURI().getPath()
        );
        
        //Writing Response
        return response.writeWith(
            Mono.just(response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8)))
        );
    }

    //Filter Order : higher priority
    @Override
    public int getOrder() {
        return -100; 
    }
}

package com.spendsmart.auth.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    private Key getSignKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public String generateToken(String email, String role) {
        return generateToken(email, role, null, null);
    }

    public String generateToken(String email, String role, String name) {
        return generateToken(email, role, name, null);
    }

    public String generateToken(String email, String role, String name, Long userId) {

        //CREATE BUILDER
        var builder = Jwts.builder()
                .setSubject(email)                              //Main identifier
                .claim("role", role);                     //additional claim
        if (name != null && !name.isEmpty()) {
            builder.claim("name", name);                  //additional claim
        }
        if (userId != null) {
            builder.claim("userId", userId.toString());   //claim
        }
        return builder
                .setIssuedAt(new Date())                        //current time
                .setExpiration(new Date(
                    System.currentTimeMillis() + expiration))   //expiration time
                .signWith(getSignKey())                         //Creates cryptographic signing key
                .compact();                                     //convert to string
    }

    public String extractEmail(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignKey())
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public String extractRole(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignKey())
                .build()
                .parseClaimsJws(token)
                .getBody()
                .get("role", String.class);
    }

    public String extractName(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignKey())
                .build()
                .parseClaimsJws(token)
                .getBody()
                .get("name", String.class);
    }

    public String extractUserId(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignKey())
                .build()
                .parseClaimsJws(token)
                .getBody()
                .get("userId", String.class);
    }

    public boolean validateToken(String token) {
        try {
            //parses token
            Jwts.parserBuilder()
                    .setSigningKey(getSignKey())
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
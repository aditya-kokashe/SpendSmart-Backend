package com.spendsmart.category.service;

import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class UserServiceImpl implements UserService {
    
    // Simple in-memory user mapping for demo purposes
    // In production, this would call a User Service or use JWT claims
    private static final ConcurrentMap<String, Long> USER_EMAIL_TO_ID = new ConcurrentHashMap<>();
    private static final ConcurrentMap<Long, String> USER_ID_TO_EMAIL = new ConcurrentHashMap<>();
    
    static {
        // Initialize with some demo users
        USER_EMAIL_TO_ID.put("user@example.com", 1L);
        USER_EMAIL_TO_ID.put("admin@example.com", 2L);
        USER_ID_TO_EMAIL.put(1L, "user@example.com");
        USER_ID_TO_EMAIL.put(2L, "admin@example.com");
    }
    
    @Override
    public Long getUserIdFromEmail(String userEmail) {
        if (userEmail == null || userEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("User email cannot be null or empty");
        }
        
        // For demo purposes, use email hash as consistent ID
        // In production, this would call User Service or parse JWT
        Long userId = USER_EMAIL_TO_ID.get(userEmail.toLowerCase());
        if (userId == null) {
            userId = (long) Math.abs(userEmail.hashCode());
            USER_EMAIL_TO_ID.put(userEmail.toLowerCase(), userId);
            USER_ID_TO_EMAIL.put(userId, userEmail);
        }
        return userId;
    }
    
    @Override
    public String getEmailFromUserId(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }
        
        return USER_ID_TO_EMAIL.get(userId);
    }
}

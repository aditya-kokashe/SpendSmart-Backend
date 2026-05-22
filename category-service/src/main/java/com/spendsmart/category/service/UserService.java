package com.spendsmart.category.service;

public interface UserService {
    
    Long getUserIdFromEmail(String userEmail);
    
    String getEmailFromUserId(Long userId);
}

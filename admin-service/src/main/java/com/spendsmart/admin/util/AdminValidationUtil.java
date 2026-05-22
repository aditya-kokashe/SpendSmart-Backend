package com.spendsmart.admin.util;

import com.spendsmart.admin.exception.UnauthorizedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class AdminValidationUtil {
    
    /**
     * Centralized admin validation using Gateway headers
     * Gateway validates JWT and passes X-User-Email and X-User-Role headers
     */
    public void validateAdminAccess(String email, String role, String authorizationHeader) {
        log.debug("Validating admin access for user: {}, role: {}", email, role);
        
        // Validate role from Gateway header
        if (!"ADMIN".equals(role)) {
            log.error("Access denied for role: {}", role);
            throw new UnauthorizedException("Access Denied: ADMIN role required");
        }
        
        log.info("Admin access validated for user: {}", email);
    }
}

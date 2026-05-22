package com.spendsmart.admin.service.impl;

import com.spendsmart.admin.client.*;
import com.spendsmart.admin.dto.*;
import com.spendsmart.admin.exception.AdminServiceException;
import com.spendsmart.admin.exception.ServiceUnavailableException;
import com.spendsmart.admin.exception.UnauthorizedException;
import com.spendsmart.admin.service.AdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Collections;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminServiceImpl implements AdminService {

    private final AuthServiceClient authServiceClient;
    private final AnalyticsServiceClient analyticsServiceClient;
    private final CategoryServiceClient categoryServiceClient;

    @Override
    public List<UserDTO> getAllUsers(String email, String role) {
        log.info("Fetching all users for admin: {}", email);
        try {
            return authServiceClient.getAllUsers(email, role);
        } catch (Exception e) {
            log.error("Failed to fetch users from auth service: {}", e.getMessage());
            throw new ServiceUnavailableException("Unable to retrieve user data", e);
        }
    }

    @Override
    public List<UserDTO> getAllUsers(String email, String role, Integer page, Integer size) {
        log.info("Fetching users for admin: {} (page={}, size={})", email, page, size);
        
        // For backward compatibility, if pagination parameters are default values, 
        // call the existing method
        if (page == 0 && size >= 1000) {
            return getAllUsers(email, role);
        }
        
        try {
            List<UserDTO> allUsers = authServiceClient.getAllUsers(email, role);
            
            // Simple pagination implementation
            int startIndex = page * size;
            int endIndex = Math.min(startIndex + size, allUsers.size());
            
            if (startIndex >= allUsers.size()) {
                return Collections.emptyList();
            }
            
            return allUsers.subList(startIndex, endIndex);
        } catch (Exception e) {
            log.error("Failed to fetch users from auth service: {}", e.getMessage());
            throw new ServiceUnavailableException("Unable to retrieve user data", e);
        }
    }

    @Override
    public void updateUserStatus(Long id, String status, String email, String role) {
        log.info("Updating user status for user {} to {} by admin: {}", id, status, email);
        
        if (!"ACTIVE".equalsIgnoreCase(status) && !"INACTIVE".equalsIgnoreCase(status)) {
            throw new AdminServiceException("Invalid status. Use ACTIVE or INACTIVE");
        }
        
        try {
            authServiceClient.updateUserStatus(id, status, email, role);
        } catch (Exception e) {
            log.error("Failed to update user status: {}", e.getMessage());
            throw new ServiceUnavailableException("Unable to update user status", e);
        }
    }

    @Override
    public void deleteUser(Long id, String email, String role) {
        log.info("Deleting user {} by admin: {}", id, email);
        try {
            authServiceClient.deleteUser(id, email, role);
        } catch (Exception e) {
            log.error("Failed to delete user: {}", e.getMessage());
            throw new ServiceUnavailableException("Unable to delete user", e);
        }
    }

    @Override
    public List<CategoryDTO> getAllCategories(String email, String role) {
        log.info("Fetching all categories for admin: {}", email);
        try {
            return categoryServiceClient.getAllCategories(email, role);
        } catch (Exception e) {
            log.error("Failed to fetch categories from category service: {}", e.getMessage());
            throw new ServiceUnavailableException("Unable to retrieve category data", e);
        }
    }

    @Override
    public List<CategoryDTO> getUserCategories(String email, String role, String userEmail) {
        log.info("Admin {} fetching categories for user: {}", email, userEmail);
        try {
            return categoryServiceClient.getUserCategories(email, role, userEmail);
        } catch (Exception e) {
            log.error("Failed to fetch user categories from category service: {}", e.getMessage());
            throw new ServiceUnavailableException("Unable to retrieve user category data", e);
        }
    }

    @Override
    public void deleteAnyCategory(Long id, String email, String role) {
        log.info("Admin {} deleting category: {}", email, id);
        try {
            categoryServiceClient.deleteAnyCategory(email, role, id);
        } catch (Exception e) {
            log.error("Failed to delete category: {}", e.getMessage());
            throw new ServiceUnavailableException("Unable to delete category", e);
        }
    }

    @Override
    public AdminDashboardResponse getDashboard(String email, String role) {
        log.info("Generating dashboard for admin: {}", email);
        
        AdminDashboardResponse dashboard = new AdminDashboardResponse();
        
        // Initialize with default values
        dashboard.setTotalUsers(0L);
        dashboard.setActiveUsers(0L);
        dashboard.setInactiveUsers(0L);
        
        // Safe call to get user statistics with fallback
        try {
            List<UserDTO> users = authServiceClient.getAllUsers(email, role);
            dashboard.setTotalUsers((long) users.size());
            dashboard.setActiveUsers(users.stream().mapToLong(u -> "ACTIVE".equals(u.getStatus()) ? 1 : 0).sum());
            dashboard.setInactiveUsers(users.stream().mapToLong(u -> "INACTIVE".equals(u.getStatus()) ? 1 : 0).sum());
        } catch (Exception e) {
            log.warn("Failed to fetch user statistics for dashboard: {}", e.getMessage());
            // Keep default values
        }
        
        // Try to get analytics data from analytics service
        try {
            AnalyticsResponse analytics = analyticsServiceClient.getAdminDashboard(email, role);
            // You can map analytics data to dashboard if needed
            log.info("Successfully fetched analytics data for dashboard");
        } catch (Exception e) {
            log.warn("Failed to fetch analytics data for dashboard: {}", e.getMessage());
            // Keep default values
        }
        
        log.info("Dashboard generated successfully with {} users", dashboard.getTotalUsers());
        
        return dashboard;
    }
}

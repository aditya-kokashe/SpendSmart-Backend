package com.spendsmart.admin.service;

import com.spendsmart.admin.dto.*;

import java.util.List;

public interface AdminService {

    // User Management
    List<UserDTO> getAllUsers(String email, String role);
    List<UserDTO> getAllUsers(String email, String role, Integer page, Integer size);
    void updateUserStatus(Long id, String status, String email, String role);
    void deleteUser(Long id, String email, String role);

    // Category Management
    List<CategoryDTO> getAllCategories(String email, String role);
    List<CategoryDTO> getUserCategories(String email, String role, String userEmail);
    void deleteAnyCategory(Long id, String email, String role);

    // Analytics
    AdminDashboardResponse getDashboard(String email, String role);
}

package com.spendsmart.admin.controller;

import com.spendsmart.admin.dto.*;
import com.spendsmart.admin.service.AdminService;
import com.spendsmart.admin.util.AdminValidationUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin Management", description = "APIs for admin operations")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final AdminService adminService;
    private final AdminValidationUtil adminValidationUtil;

    // ==================== USER MANAGEMENT ====================

    @GetMapping("/users")
    @Operation(summary = "Get all users (admin only)")
    public List<UserDTO> getAllUsers(
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Parameter(description = "JWT token for authorization")
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "Page number (optional, default: 0)")
            @RequestParam(defaultValue = "0") Integer page,
            @Parameter(description = "Page size (optional, default: 1000)")
            @RequestParam(defaultValue = "1000") Integer size) {

        adminValidationUtil.validateAdminAccess(email, role, authorization);
        log.info("Admin {} requesting all users (page={}, size={})", email, page, size);
        return adminService.getAllUsers(email, role, page, size);
    }

    @PutMapping("/users/{id}/status")
    @Operation(summary = "Update user status (admin only)")
    public void updateUserStatus(
            @PathVariable Long id,
            @RequestBody String status,
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Parameter(description = "JWT token for authorization")
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        adminValidationUtil.validateAdminAccess(email, role, authorization);
        log.info("Admin {} updating status for user {} to {}", email, id, status);
        adminService.updateUserStatus(id, status, email, role);
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Delete user (admin only)")
    public void deleteUser(
            @PathVariable Long id,
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Parameter(description = "JWT token for authorization")
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        adminValidationUtil.validateAdminAccess(email, role, authorization);
        log.info("Admin {} deleting user {}", email, id);
        adminService.deleteUser(id, email, role);
    }

    // ==================== CATEGORY MANAGEMENT ====================

    @GetMapping("/categories")
    @Operation(summary = "Get all categories (admin only)")
    public List<CategoryDTO> getAllCategories(
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Parameter(description = "JWT token for authorization")
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        adminValidationUtil.validateAdminAccess(email, role, authorization);
        log.info("Admin {} requesting all categories", email);
        return adminService.getAllCategories(email, role);
    }

    @GetMapping("/categories/user/{userEmail}")
    @Operation(summary = "Get categories for specific user (admin only)")
    public List<CategoryDTO> getUserCategories(
            @PathVariable String userEmail,
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Parameter(description = "JWT token for authorization")
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        adminValidationUtil.validateAdminAccess(email, role, authorization);
        log.info("Admin {} requesting categories for user: {}", email, userEmail);
        return adminService.getUserCategories(email, role, userEmail);
    }

    @DeleteMapping("/categories/{id}")
    @Operation(summary = "Delete any category (admin only)")
    public void deleteAnyCategory(
            @PathVariable Long id,
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Parameter(description = "JWT token for authorization")
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        adminValidationUtil.validateAdminAccess(email, role, authorization);
        log.info("Admin {} deleting category {}", email, id);
        adminService.deleteAnyCategory(id, email, role);
    }

    // ==================== ANALYTICS ====================

    @GetMapping("/dashboard")
    @Operation(summary = "Get admin dashboard statistics")
    public AdminDashboardResponse getDashboard(
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Parameter(description = "JWT token for authorization")
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        adminValidationUtil.validateAdminAccess(email, role, authorization);
        log.info("Admin {} requesting dashboard", email);
        return adminService.getDashboard(email, role);
    }
}

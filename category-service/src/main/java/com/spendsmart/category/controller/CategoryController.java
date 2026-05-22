package com.spendsmart.category.controller;

import com.spendsmart.category.dto.CategoryRequest;
import com.spendsmart.category.entity.Category;
import com.spendsmart.category.entity.CategoryType;
import com.spendsmart.category.repository.CategoryRepository;
import com.spendsmart.category.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Category Management", description = "APIs for managing categories")
@SecurityRequirement(name = "bearerAuth")
public class CategoryController {

    private final CategoryService categoryService;
    private final CategoryRepository categoryRepository;

    private void validateEmailHeader(String email) {
        if (email == null || email.isEmpty()) {
            log.error("Missing X-User-Email header");
            throw new RuntimeException("Missing X-User-Email header. Use API Gateway or provide header manually (e.g., user@example.com)");
        }
    }

    private void validateAdminRole(String role) {
        if (!"ADMIN".equals(role)) {
            log.error("Access denied for role: {}", role);
            throw new RuntimeException("Access Denied: ADMIN role required");
        }
    }

    @Operation(summary = "Create a new category")
    @PostMapping
    public Category createCategory(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Valid @RequestBody CategoryRequest request) {

        validateEmailHeader(email);
        log.info("Creating category for user: {}", email);
        return categoryService.createCategory(email, request);
    }

    @GetMapping
    @Operation(summary = "Get all categories for user")
    public List<Category> getCategories(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email) {

        validateEmailHeader(email);
        log.info("Retrieving categories for user: {}", email);
        return categoryService.getCategories(email);
    }

    @GetMapping("/type/{type}")
    @Operation(summary = "Get categories by type for user")
    public List<Category> getCategoriesByType(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @PathVariable CategoryType type) {

        validateEmailHeader(email);
        return categoryService.getCategoriesByType(email, type);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update category")
    public Category updateCategory(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @PathVariable Long id,
            @RequestBody CategoryRequest request) {

        validateEmailHeader(email);
        return categoryService.updateCategory(id, email, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete category")
    public void deleteCategory(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @PathVariable Long id) {

        validateEmailHeader(email);
        log.info("Deleting category {} for user: {}", id, email);
        categoryService.deleteCategory(id, email);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get category by ID (for validation)")
    public Category getCategoryById(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @PathVariable Long id) {

        validateEmailHeader(email);
        return categoryService.getCategoryById(id);
    }

    // ==================== ADMIN ENDPOINTS ====================

    @GetMapping("/admin/all")
    @Operation(summary = "Get all categories (admin only)")
    public List<Category> getAllCategories(
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        validateAdminRole(role);
        log.info("Admin {} retrieving all categories", email);
        return categoryRepository.findAll();
    }

    @GetMapping("/admin/user/{userEmail}")
    @Operation(summary = "Get categories for specific user (admin only)")
    public List<Category> getUserCategories(
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable String userEmail) {

        validateAdminRole(role);
        log.info("Admin {} retrieving categories for user: {}", email, userEmail);
        return categoryService.getCategories(userEmail);
    }

    @DeleteMapping("/admin/{id}")
    @Operation(summary = "Delete any category (admin only)")
    public void deleteAnyCategory(
            @Parameter(description = "User email from JWT token")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User role from JWT token")
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable Long id) {

        validateAdminRole(role);
        log.info("Admin {} deleting category {}", email, id);
        categoryRepository.deleteById(id);
    }
}
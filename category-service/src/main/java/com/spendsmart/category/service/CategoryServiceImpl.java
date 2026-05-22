package com.spendsmart.category.service;

import com.spendsmart.category.dto.CategoryRequest;
import com.spendsmart.category.entity.Category;
import com.spendsmart.category.entity.CategoryType;
import com.spendsmart.category.exception.CategoryNotFoundException;
import com.spendsmart.category.exception.DuplicateCategoryException;
import com.spendsmart.category.exception.UnauthorizedException;
import com.spendsmart.category.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserService userService;

    @Override
    @Transactional
    public Category createCategory(String userEmail, CategoryRequest request) {
        log.info("Creating category for user: {}", userEmail);

        Long userId = userService.getUserIdFromEmail(userEmail);
        
        // Normalize category name for case-insensitive duplicate check
        String normalizedName = request.getName().trim().toLowerCase();
        
        // Check for duplicate category names (case-insensitive)
        if (categoryRepository.existsByUserIdAndNameIgnoreCaseAndIsDeletedFalse(userId, normalizedName)) {
            throw new DuplicateCategoryException("Category '" + request.getName() + "' already exists");
        }

        Category category = new Category();
        category.setUserId(userId);
        category.setName(request.getName().trim());
        category.setType(request.getType());
        category.setBudgetLimit(request.getBudgetLimit());
        category.setIsDefault(false);
        category.setIsDeleted(false);

        Category savedCategory = categoryRepository.save(category);
        log.info("Category created successfully with ID: {}", savedCategory.getId());

        return savedCategory;
    }

    @Override
    public List<Category> getCategories(String userEmail) {
        Long userId = userService.getUserIdFromEmail(userEmail);
        return categoryRepository.findByUserIdAndIsDeletedFalse(userId);
    }

    @Override
    public List<Category> getCategoriesByType(String userEmail, CategoryType type) {
        Long userId = userService.getUserIdFromEmail(userEmail);
        return categoryRepository.findByUserIdAndTypeAndIsDeletedFalse(userId, type.name());
    }

    @Override
    @Transactional
    public Category updateCategory(Long id, String userEmail, CategoryRequest request) {
        log.info("Updating category {} for user: {}", id, userEmail);
        
        Category category = categoryRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found with ID: " + id));

        // Verify user authorization
        Long currentUserId = userService.getUserIdFromEmail(userEmail);
        if (!category.getUserId().equals(currentUserId)) {
            throw new UnauthorizedException("You are not authorized to update this category");
        }

        // Check if new name conflicts with existing categories (excluding current one)
        String normalizedName = request.getName().trim().toLowerCase();
        Optional<Category> existingCategory = categoryRepository.findByUserIdAndNameIgnoreCaseAndIsDeletedFalse(currentUserId, normalizedName);
        if (existingCategory.isPresent() && !existingCategory.get().getId().equals(id)) {
            throw new DuplicateCategoryException("Category '" + request.getName() + "' already exists");
        }

        category.setName(request.getName().trim());
        category.setType(request.getType());
        category.setBudgetLimit(request.getBudgetLimit());

        Category updatedCategory = categoryRepository.save(category);
        log.info("Category updated successfully with ID: {}", updatedCategory.getId());

        return updatedCategory;
    }

    @Override
    @Transactional
    public void deleteCategory(Long id, String userEmail) {
        log.info("Deleting category {} for user: {}", id, userEmail);
        
        Category category = categoryRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found with ID: " + id));

        // Verify user authorization
        Long currentUserId = userService.getUserIdFromEmail(userEmail);
        if (!category.getUserId().equals(currentUserId)) {
            throw new UnauthorizedException("You are not authorized to delete this category");
        }

        // Soft delete - mark as deleted instead of removing from database
        category.setIsDeleted(true);
        categoryRepository.save(category);
        
        log.info("Category soft-deleted successfully with ID: {}", id);
    }

    /**
     * Get category by ID for validation purposes
     */
    public Category getCategoryById(Long categoryId) {
        return categoryRepository.findByIdAndIsDeletedFalse(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found with ID: " + categoryId));
    }
}

package com.spendsmart.category.service;

import com.spendsmart.category.dto.CategoryRequest;
import com.spendsmart.category.entity.Category;
import com.spendsmart.category.entity.CategoryType;

import java.util.List;

public interface CategoryService {

    Category createCategory(String userEmail, CategoryRequest request);

    List<Category> getCategories(String userEmail);

    List<Category> getCategoriesByType(String userEmail, CategoryType type);

    Category updateCategory(Long id, String userEmail, CategoryRequest request);

    void deleteCategory(Long id, String userEmail);

    Category getCategoryById(Long categoryId);
}
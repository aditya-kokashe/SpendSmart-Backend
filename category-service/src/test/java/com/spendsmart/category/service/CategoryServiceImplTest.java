package com.spendsmart.category.service;

import com.spendsmart.category.dto.CategoryRequest;
import com.spendsmart.category.entity.Category;
import com.spendsmart.category.entity.CategoryType;
import com.spendsmart.category.exception.CategoryNotFoundException;
import com.spendsmart.category.exception.DuplicateCategoryException;
import com.spendsmart.category.exception.UnauthorizedException;
import com.spendsmart.category.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private UserService userService;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    private final String USER_EMAIL = "test@example.com";
    private final Long USER_ID = 1L;
    private CategoryRequest validRequest;
    private Category savedCategory;

    @BeforeEach
    void setUp() {
        validRequest = new CategoryRequest();
        validRequest.setName("Food & Dining");
        validRequest.setType("EXPENSE");
        validRequest.setBudgetLimit(5000.0);

        savedCategory = new Category();
        savedCategory.setId(100L);
        savedCategory.setUserId(USER_ID);
        savedCategory.setName("Food & Dining");
        savedCategory.setType("EXPENSE");
        savedCategory.setBudgetLimit(5000.0);
        savedCategory.setIsDefault(false);
        savedCategory.setIsDeleted(false);
    }

    // ================== createCategory Tests ==================

    @Test
    void givenValidRequest_whenCreateCategory_thenSuccess() {
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.existsByUserIdAndNameIgnoreCaseAndIsDeletedFalse(USER_ID, "food & dining"))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(savedCategory);

        Category result = categoryService.createCategory(USER_EMAIL, validRequest);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getName()).isEqualTo("Food & Dining");
        assertThat(result.getType()).isEqualTo("EXPENSE");
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void givenDuplicateCategory_whenCreateCategory_thenThrowsException() {
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.existsByUserIdAndNameIgnoreCaseAndIsDeletedFalse(USER_ID, "food & dining"))
                .thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(USER_EMAIL, validRequest))
                .isInstanceOf(DuplicateCategoryException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void givenCategoryWithDifferentCase_whenCreateCategory_thenSuccess() {
        validRequest.setName("FOOD & DINING");
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.existsByUserIdAndNameIgnoreCaseAndIsDeletedFalse(USER_ID, "food & dining"))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(savedCategory);

        Category result = categoryService.createCategory(USER_EMAIL, validRequest);

        assertThat(result.getName()).isEqualTo("Food & Dining"); // Service trims whitespace but preserves original case
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void givenCategoryWithWhitespace_whenCreateCategory_thenTrimmed() {
        validRequest.setName("  Food & Dining  ");
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.existsByUserIdAndNameIgnoreCaseAndIsDeletedFalse(USER_ID, "food & dining"))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(savedCategory);

        Category result = categoryService.createCategory(USER_EMAIL, validRequest);

        assertThat(result.getName()).isEqualTo("Food & Dining");
        verify(categoryRepository).save(any(Category.class));
    }

    // ================== getCategories Tests ==================

    @Test
    void givenValidEmail_whenGetCategories_thenReturnsList() {
        List<Category> categories = Arrays.asList(savedCategory);
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.findByUserIdAndIsDeletedFalse(USER_ID)).thenReturn(categories);

        List<Category> result = categoryService.getCategories(USER_EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(100L);
        verify(categoryRepository).findByUserIdAndIsDeletedFalse(USER_ID);
    }

    @Test
    void givenNoCategories_whenGetCategories_thenReturnsEmptyList() {
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.findByUserIdAndIsDeletedFalse(USER_ID)).thenReturn(Collections.emptyList());

        List<Category> result = categoryService.getCategories(USER_EMAIL);

        assertThat(result).isEmpty();
        verify(categoryRepository).findByUserIdAndIsDeletedFalse(USER_ID);
    }

    // ================== getCategoriesByType Tests ==================

    @Test
    void givenValidType_whenGetCategoriesByType_thenReturnsList() {
        List<Category> categories = Arrays.asList(savedCategory);
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.findByUserIdAndTypeAndIsDeletedFalse(USER_ID, "EXPENSE")).thenReturn(categories);

        List<Category> result = categoryService.getCategoriesByType(USER_EMAIL, CategoryType.EXPENSE);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getType()).isEqualTo("EXPENSE");
        verify(categoryRepository).findByUserIdAndTypeAndIsDeletedFalse(USER_ID, "EXPENSE");
    }

    @Test
    void givenNoCategoriesOfType_whenGetCategoriesByType_thenReturnsEmptyList() {
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.findByUserIdAndTypeAndIsDeletedFalse(USER_ID, "INCOME")).thenReturn(Collections.emptyList());

        List<Category> result = categoryService.getCategoriesByType(USER_EMAIL, CategoryType.INCOME);

        assertThat(result).isEmpty();
        verify(categoryRepository).findByUserIdAndTypeAndIsDeletedFalse(USER_ID, "INCOME");
    }

    // ================== updateCategory Tests ==================

    @Test
    void givenValidRequest_whenUpdateCategory_thenSuccess() {
        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(savedCategory));
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.findByUserIdAndNameIgnoreCaseAndIsDeletedFalse(USER_ID, "travel"))
                .thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenReturn(savedCategory);

        CategoryRequest updateRequest = new CategoryRequest();
        updateRequest.setName("Travel");
        updateRequest.setType("EXPENSE");
        updateRequest.setBudgetLimit(3000.0);

        Category result = categoryService.updateCategory(100L, USER_EMAIL, updateRequest);

        assertThat(result.getId()).isEqualTo(100L);
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void givenNonExistentCategory_whenUpdateCategory_thenThrowsException() {
        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.updateCategory(100L, USER_EMAIL, validRequest))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void givenUnauthorizedUser_whenUpdateCategory_thenThrowsException() {
        Category otherUserCategory = new Category();
        otherUserCategory.setId(100L);
        otherUserCategory.setUserId(2L); // Different user

        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(otherUserCategory));
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);

        assertThatThrownBy(() -> categoryService.updateCategory(100L, USER_EMAIL, validRequest))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("not authorized");
    }

    @Test
    void givenDuplicateName_whenUpdateCategory_thenThrowsException() {
        Category existingCategory = new Category();
        existingCategory.setId(200L);
        existingCategory.setUserId(USER_ID);

        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(savedCategory));
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.findByUserIdAndNameIgnoreCaseAndIsDeletedFalse(USER_ID, "travel"))
                .thenReturn(Optional.of(existingCategory));

        CategoryRequest updateRequest = new CategoryRequest();
        updateRequest.setName("Travel");

        assertThatThrownBy(() -> categoryService.updateCategory(100L, USER_EMAIL, updateRequest))
                .isInstanceOf(DuplicateCategoryException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void givenSameCategoryName_whenUpdateCategory_thenSuccess() {
        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(savedCategory));
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);
        when(categoryRepository.findByUserIdAndNameIgnoreCaseAndIsDeletedFalse(USER_ID, "food & dining"))
                .thenReturn(Optional.of(savedCategory)); // Same category
        when(categoryRepository.save(any(Category.class))).thenReturn(savedCategory);

        CategoryRequest updateRequest = new CategoryRequest();
        updateRequest.setName("Food & Dining");
        updateRequest.setBudgetLimit(6000.0);

        Category result = categoryService.updateCategory(100L, USER_EMAIL, updateRequest);

        assertThat(result.getId()).isEqualTo(100L);
        verify(categoryRepository).save(any(Category.class));
    }

    // ================== deleteCategory Tests ==================

    @Test
    void givenValidId_whenDeleteCategory_thenSuccess() {
        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(savedCategory));
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);

        categoryService.deleteCategory(100L, USER_EMAIL);

        verify(categoryRepository).save(savedCategory);
        assertThat(savedCategory.getIsDeleted()).isTrue();
    }

    @Test
    void givenNonExistentCategory_whenDeleteCategory_thenThrowsException() {
        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.deleteCategory(100L, USER_EMAIL))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void givenUnauthorizedUser_whenDeleteCategory_thenThrowsException() {
        Category otherUserCategory = new Category();
        otherUserCategory.setId(100L);
        otherUserCategory.setUserId(2L); // Different user

        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(otherUserCategory));
        when(userService.getUserIdFromEmail(USER_EMAIL)).thenReturn(USER_ID);

        assertThatThrownBy(() -> categoryService.deleteCategory(100L, USER_EMAIL))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("not authorized");
    }

    // ================== getCategoryById Tests ==================

    @Test
    void givenValidId_whenGetCategoryById_thenReturnsCategory() {
        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(savedCategory));

        Category result = categoryService.getCategoryById(100L);

        assertThat(result.getId()).isEqualTo(100L);
        verify(categoryRepository).findByIdAndIsDeletedFalse(100L);
    }

    @Test
    void givenNonExistentId_whenGetCategoryById_thenThrowsException() {
        when(categoryRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategoryById(100L))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("not found");
    }
}

package com.spendsmart.category.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spendsmart.category.dto.CategoryRequest;
import com.spendsmart.category.entity.Category;
import com.spendsmart.category.entity.CategoryType;
import com.spendsmart.category.service.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = CategoryController.class, excludeAutoConfiguration = {
    org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
})
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CategoryService categoryService;
    @MockBean
    private com.spendsmart.category.repository.CategoryRepository categoryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private CategoryRequest validRequest;
    private Category sampleCategory;

    @BeforeEach
    void setUp() {
        validRequest = new CategoryRequest();
        validRequest.setName("Food & Dining");
        validRequest.setType("EXPENSE");
        validRequest.setBudgetLimit(5000.0);

        sampleCategory = new Category();
        sampleCategory.setId(100L);
        sampleCategory.setName("Food & Dining");
        sampleCategory.setType("EXPENSE");
        sampleCategory.setBudgetLimit(5000.0);
    }

    @Test
    void givenValidRequest_whenCreateCategory_thenSuccess() throws Exception {
        when(categoryService.createCategory(anyString(), any(CategoryRequest.class))).thenReturn(sampleCategory);

        mockMvc.perform(post("/api/categories")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("Food & Dining"));
    }

    @Test
    void givenMissingEmailHeader_whenCreateCategory_thenThrowsException() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenValidEmail_whenGetCategories_thenReturnsList() throws Exception {
        List<Category> categories = Arrays.asList(sampleCategory);
        when(categoryService.getCategories(anyString())).thenReturn(categories);

        mockMvc.perform(get("/api/categories")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(100));
    }

    @Test
    void givenValidType_whenGetCategoriesByType_thenReturnsList() throws Exception {
        List<Category> categories = Arrays.asList(sampleCategory);
        when(categoryService.getCategoriesByType(anyString(), any(CategoryType.class))).thenReturn(categories);

        mockMvc.perform(get("/api/categories/type/EXPENSE")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].type").value("EXPENSE"));
    }

    @Test
    void givenValidRequest_whenUpdateCategory_thenSuccess() throws Exception {
        when(categoryService.updateCategory(anyLong(), anyString(), any(CategoryRequest.class))).thenReturn(sampleCategory);

        mockMvc.perform(put("/api/categories/100")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100));
    }

    @Test
    void givenValidId_whenDeleteCategory_thenSuccess() throws Exception {
        mockMvc.perform(delete("/api/categories/100")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenValidId_whenGetCategoryById_thenSuccess() throws Exception {
        when(categoryService.getCategoryById(anyLong())).thenReturn(sampleCategory);

        mockMvc.perform(get("/api/categories/100")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100));
    }

    @Test
    void givenAdminRole_whenGetAllCategories_thenSuccess() throws Exception {
        List<Category> categories = Arrays.asList(sampleCategory);
        when(categoryRepository.findAll()).thenReturn(categories);

        mockMvc.perform(get("/api/categories/admin/all")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void givenNonAdminRole_whenGetAllCategories_thenThrowsException() throws Exception {
        mockMvc.perform(get("/api/categories/admin/all")
                        .header("X-User-Email", "user@example.com")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Access Denied: ADMIN role required")));
    }

    @Test
    void givenAdminRole_whenGetUserCategories_thenSuccess() throws Exception {
        List<Category> categories = Arrays.asList(sampleCategory);
        when(categoryService.getCategories(anyString())).thenReturn(categories);

        mockMvc.perform(get("/api/categories/admin/user/test@example.com")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void givenAdminRole_whenDeleteAnyCategory_thenSuccess() throws Exception {
        mockMvc.perform(delete("/api/categories/admin/100")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
    }
}

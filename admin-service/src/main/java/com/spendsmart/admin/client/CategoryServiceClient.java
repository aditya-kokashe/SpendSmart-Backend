package com.spendsmart.admin.client;

import com.spendsmart.admin.dto.CategoryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "category-service")
public interface CategoryServiceClient {

    @GetMapping("/api/categories/admin/all")
    List<CategoryDTO> getAllCategories(@RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Role") String role);

    @GetMapping("/api/categories/admin/user/{userEmail}")
    List<CategoryDTO> getUserCategories(@RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Role") String role, @PathVariable String userEmail);

    @DeleteMapping("/api/categories/admin/{id}")
    void deleteAnyCategory(@RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Role") String role, @PathVariable Long id);
}

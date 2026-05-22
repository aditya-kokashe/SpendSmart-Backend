package com.spendsmart.budget.client;

import com.spendsmart.budget.dto.CategoryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.List;

@FeignClient(name = "category-service")
public interface CategoryServiceClient {

    @GetMapping("/api/categories")
    List<CategoryDTO> getCategories(@RequestHeader("X-User-Email") String email);

    @GetMapping("/api/categories/{id}")
    CategoryDTO getCategoryById(@RequestHeader("X-User-Email") String email, @PathVariable("id") Long id);

    @PostMapping("/api/categories")
    CategoryDTO createCategory(@RequestHeader("X-User-Email") String email, @RequestBody CategoryDTO categoryDTO);
}

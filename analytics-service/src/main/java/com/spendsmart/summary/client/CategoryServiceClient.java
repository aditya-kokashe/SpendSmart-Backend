package com.spendsmart.summary.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.List;
import java.util.Map;

@FeignClient(name = "category-service")
public interface CategoryServiceClient {

    @GetMapping("/api/categories")
    List<Map<String, Object>> getCategories(
        @RequestHeader("X-User-Email") String userEmail,
        @RequestHeader("X-User-Id") String userId
    );
}

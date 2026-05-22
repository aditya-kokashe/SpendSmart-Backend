package com.spendsmart.summary.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.List;
import java.util.Map;

@FeignClient(name = "expense-service")
public interface ExpenseServiceClient {
    
    @GetMapping("/api/expenses")
    List<Map<String, Object>> getExpenses(
        @RequestHeader("X-User-Email") String userEmail,
        @RequestHeader("X-User-Id") String userId
    );
}

package com.spendsmart.recurring.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Map;

@FeignClient(name = "expense-service")
public interface ExpenseServiceClient {
    
    @PostMapping("/api/expenses")
    void createExpense(
        @RequestBody Map<String, Object> expenseRequest,
        @RequestHeader("X-User-Id") String userId,
        @RequestHeader("X-User-Email") String userEmail
    );
}

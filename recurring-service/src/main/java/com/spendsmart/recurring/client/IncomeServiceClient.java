package com.spendsmart.recurring.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Map;

@FeignClient(name = "income-service")
public interface IncomeServiceClient {
    
    @PostMapping("/api/incomes")
    void createIncome(
        @RequestBody Map<String, Object> incomeRequest,
        @RequestHeader("X-User-Id") String userId,
        @RequestHeader("X-User-Email") String userEmail
    );
}

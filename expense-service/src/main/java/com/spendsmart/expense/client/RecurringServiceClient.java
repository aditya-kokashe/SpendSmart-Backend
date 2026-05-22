package com.spendsmart.expense.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Map;

@FeignClient(name = "recurring-service")
public interface RecurringServiceClient {
    
    @PostMapping("/api/recurring")
    void createRecurringRule(
        @RequestHeader("X-User-Email") String userEmail,
        @RequestHeader("X-User-Id") String userId,
        @RequestBody Map<String, Object> recurringRuleRequest
    );
}

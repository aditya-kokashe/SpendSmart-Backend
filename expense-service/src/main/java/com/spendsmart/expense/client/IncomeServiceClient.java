package com.spendsmart.expense.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "income-service")
public interface IncomeServiceClient {

    @GetMapping("/api/incomes/total")
    Double getTotalIncome(@RequestHeader("X-User-Email") String userEmail);
}

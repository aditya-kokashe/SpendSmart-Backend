package com.spendsmart.budget.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@FeignClient(name = "expense-service")
public interface ExpenseServiceClient {

    @GetMapping("/api/expenses/user/{userId}/category/{categoryId}")
    List<ExpenseDTO> getExpensesByUserAndCategory(
        @PathVariable Long userId,
        @PathVariable Long categoryId,
        @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
        @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
        @RequestHeader("X-User-Email") String userEmail
    );

    // Inner class for expense DTO
    class ExpenseDTO {
        private Long id;
        private Double amount;
        private LocalDate date;
        private Long categoryId;
        
        // Getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        
        public Double getAmount() { return amount; }
        public void setAmount(Double amount) { this.amount = amount; }
        
        public LocalDate getDate() { return date; }
        public void setDate(LocalDate date) { this.date = date; }
        
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    }
}

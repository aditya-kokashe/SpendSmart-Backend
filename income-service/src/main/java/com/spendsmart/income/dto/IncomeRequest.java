package com.spendsmart.income.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.time.LocalDate;

@Data
public class IncomeRequest {

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private Double amount;
    
    @NotNull(message = "Category ID is required")
    private Long categoryId;
    
    private String customCategoryName; // Optional: for creating new category
    private String source; // SALARY, FREELANCE, BUSINESS, INVESTMENT, GIFT, OTHER
    private String description;
    private Boolean isRecurring;
    private LocalDate date;
    
    // Recurring fields
    private String frequency; // DAILY, WEEKLY, MONTHLY, YEARLY
    private LocalDate startDate;
    private LocalDate endDate;
}
package com.spendsmart.expense.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.time.LocalDate;

@Data
public class ExpenseRequest {

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private Double amount;
    
    @NotNull(message = "Category ID is required")
    private Long categoryId;
    
    private String customCategoryName; // Optional: for creating new category
    private String description;
    private String paymentMethod; // CASH, CARD, UPI, BANK, WALLET
    private LocalDate date;
    
    // Recurring fields
    private Boolean isRecurring;
    private String frequency; // DAILY, WEEKLY, MONTHLY, YEARLY
    private LocalDate startDate;
    private LocalDate endDate;
}
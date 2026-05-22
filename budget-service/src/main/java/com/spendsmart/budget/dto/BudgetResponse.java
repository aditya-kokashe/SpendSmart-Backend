package com.spendsmart.budget.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BudgetResponse {
    private Long id;
    private String name;
    private Double amount;
    private Double spent;
    private Long categoryId;
    private Double alertThreshold;
    private Double percentageUsed;
    private String status; // SAFE, WARNING, EXCEEDED, OVERSPENT
    private String statusColor; // green, orange, red
    private String categoryName; // For display purposes
    private LocalDate startDate;
    private LocalDate endDate;
}

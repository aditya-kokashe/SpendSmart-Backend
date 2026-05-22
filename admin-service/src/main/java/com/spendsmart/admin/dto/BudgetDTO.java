package com.spendsmart.admin.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class BudgetDTO {
    private Long id;
    private Long userId;
    private String name;
    private String categoryName;
    private Long categoryId;
    private Double amount;
    private Double spent;
    private LocalDate startDate;
    private LocalDate endDate;
    private Double alertThreshold;
    private Boolean active;
    private String createdAt;
    private String updatedAt;
}

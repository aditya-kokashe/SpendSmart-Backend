package com.spendsmart.expense.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ExpenseDTO {
    private Long id;
    private Long userId;
    private String userEmail;
    private Double amount;
    private String description;
    private String category;
    private LocalDateTime date;
    private String status;
}

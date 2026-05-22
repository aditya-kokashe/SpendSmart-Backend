package com.spendsmart.summary.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseActivityEvent {
    private Long expenseId;
    private String userEmail;
    private String description;
    private Double amount;
    private Long categoryId;
    private String paymentMethod;
    private String date;
    private String eventType;
    private String eventTime;
}

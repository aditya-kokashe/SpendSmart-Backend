package com.spendsmart.income.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class IncomeDTO {
    private Long id;
    private Long userId;
    private String userEmail;
    private Double amount;
    private String source;
    private String description;
    private LocalDateTime date;
    private String status;
}

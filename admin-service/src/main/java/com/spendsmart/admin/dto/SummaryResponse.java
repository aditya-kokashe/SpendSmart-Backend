package com.spendsmart.admin.dto;

import lombok.Data;

import java.util.Map;

@Data
public class SummaryResponse {
    private Double totalIncome;
    private Double totalExpense;
    private Double balance;
    private Map<String, Double> categoryBreakdown;
    private Object[] monthlyComparison;
}

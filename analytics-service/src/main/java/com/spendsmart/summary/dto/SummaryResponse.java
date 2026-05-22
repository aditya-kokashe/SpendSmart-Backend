
package com.spendsmart.summary.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SummaryResponse {

    private Double totalIncome;
    private Double totalExpense;
    private Double balance;
    private Map<String, Double> categoryBreakdown;
    private List<Map<String, Object>> monthlyComparison;
    private Double monthlySpending;
    private String topCategory;
    private Double overspendingAmount;
    private String advice;
}
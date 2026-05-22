package com.spendsmart.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsResponse {
    
    private Long totalUsers;
    private Long totalExpenses;
    private Long totalIncome;
    private Double totalAmount;
    private LocalDate startDate;
    private LocalDate endDate;
    private Map<String, Double> categoryBreakdown;
    private List<UserSummary> topUsers;
    private List<CategorySummary> topCategories;
    private List<DailySummary> dailyTrends;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserSummary {
        private String userEmail;
        private Long userId;
        private Double totalExpenses;
        private Double totalIncome;
        private Integer transactionCount;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategorySummary {
        private String categoryName;
        private Long categoryId;
        private Double totalAmount;
        private Long transactionCount;
        private String type; // EXPENSE or INCOME
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailySummary {
        private LocalDate date;
        private Double totalExpenses;
        private Double totalIncome;
        private Long transactionCount;
    }
}

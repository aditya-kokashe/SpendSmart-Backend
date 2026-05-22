package com.spendsmart.summary.service;

import com.spendsmart.summary.client.CategoryServiceClient;
import com.spendsmart.summary.client.ExpenseServiceClient;
import com.spendsmart.summary.client.IncomeServiceClient;
import com.spendsmart.summary.dto.SummaryResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CachePut;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SummaryServiceImpl implements SummaryService {

    private final IncomeServiceClient incomeServiceClient;
    private final ExpenseServiceClient expenseServiceClient;
    private final CategoryServiceClient categoryServiceClient;

    @Override
    @CachePut(value = "summary", key = "#email")
    public SummaryResponse getSummary(String email, String userId) {
        log.info("Generating summary for user: {}", email);

        //Call Income Service using Feign
        List<Map<String, Object>> incomes = incomeServiceClient.getIncomes(email, userId);

        //Call Expense Service using Feign
        List<Map<String, Object>> expenses = expenseServiceClient.getExpenses(email, userId);

        //Null safety
        if (incomes == null) incomes = List.of();
        if (expenses == null) expenses = List.of();

        //Calculation
        double totalIncome = incomes.stream()
                .filter(i -> i.get("amount") != null)
                .mapToDouble(i -> Double.parseDouble(i.get("amount").toString()))
                .sum();

        double totalExpense = expenses.stream()
                .filter(e -> e.get("amount") != null)
                .mapToDouble(e -> Double.parseDouble(e.get("amount").toString()))
                .sum();

        double balance = totalIncome - totalExpense;

        //Category breakdown - map categoryId to category names
        Map<Long, Double> categoryBreakdownById = new HashMap<>();
        expenses.forEach(e -> {
            if (e.get("categoryId") != null && e.get("amount") != null) {
                Long categoryId = Long.parseLong(e.get("categoryId").toString());
                Double amount = Double.parseDouble(e.get("amount").toString());
                categoryBreakdownById.put(categoryId, categoryBreakdownById.getOrDefault(categoryId, 0.0) + amount);
            }
        });

        //Fetch category names and map to breakdown
        Map<String, Double> categoryBreakdown = new HashMap<>();
        try {
            List<Map<String, Object>> categories = categoryServiceClient.getCategories(email, userId);
            Map<Long, String> categoryMap = categories.stream()
                    .filter(c -> c.get("id") != null)
                    .collect(Collectors.toMap(
                            c -> Long.parseLong(c.get("id").toString()),
                            c -> c.get("name").toString()
                    ));
            
            categoryBreakdownById.forEach((categoryId, amount) -> {
                String categoryName = categoryMap.getOrDefault(categoryId, "Unknown");
                categoryBreakdown.put(categoryName, amount);
            });
        } catch (Exception e) {
            log.warn("Failed to fetch category names for breakdown", e);
            categoryBreakdownById.forEach((categoryId, amount) -> {
                categoryBreakdown.put("Category " + categoryId, amount);
            });
        }

        //Monthly spending (current month)
        YearMonth currentMonth = YearMonth.now();
        LocalDate startOfMonth = currentMonth.atDay(1);
        LocalDate endOfMonth = currentMonth.atEndOfMonth();
        double monthlySpending = expenses.stream()
                .filter(e -> e.get("date") != null)
                .filter(e -> e.get("amount") != null)
                .filter(e -> {
                    LocalDate expenseDate = LocalDate.parse(e.get("date").toString());
                    return !expenseDate.isBefore(startOfMonth) && !expenseDate.isAfter(endOfMonth);
                })
                .mapToDouble(e -> Double.parseDouble(e.get("amount").toString()))
                .sum();

        //Find top spending category
        String topCategory = "None";
        Map<Long, Double> categorySpending = new HashMap<>();
        expenses.forEach(e -> {
            if (e.get("categoryId") != null && e.get("amount") != null) {
                Long categoryId = Long.parseLong(e.get("categoryId").toString());
                Double amount = Double.parseDouble(e.get("amount").toString());
                categorySpending.put(categoryId, categorySpending.getOrDefault(categoryId, 0.0) + amount);
            }
        });

        if (!categorySpending.isEmpty()) {
            Map.Entry<Long, Double> topEntry = categorySpending.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .orElse(null);

            if (topEntry != null) {
                try {
                    List<Map<String, Object>> categories = categoryServiceClient.getCategories(email, userId);
                    Map<Long, String> categoryMap = categories.stream()
                            .filter(c -> c.get("id") != null)
                            .collect(Collectors.toMap(
                                    c -> Long.parseLong(c.get("id").toString()),
                                    c -> c.get("name").toString()
                            ));
                    topCategory = categoryMap.getOrDefault(topEntry.getKey(), "Unknown");
                } catch (Exception e) {
                    log.warn("Failed to fetch category names", e);
                    topCategory = "Unknown";
                }
            }
        }

        //Calculate overspending amount if balance is negative
        double overspendingAmount = 0.0;
        if (balance < 0) {
            overspendingAmount = Math.abs(balance);
        }

        //Generate advice
        String advice;
        if (balance < 0) {
            advice = "You are overspending. Reduce expenses in " + topCategory + " category.";
        } else {
            advice = "You are within budget. Keep it up!";
        }

        //Monthly comparison for last 6 months
        List<Map<String, Object>> monthlyComparison = new java.util.ArrayList<>();
        for (int monthOffset = 5; monthOffset >= 0; monthOffset--) {
            YearMonth targetMonth = YearMonth.now().minusMonths(monthOffset);
            LocalDate monthStart = targetMonth.atDay(1);
            LocalDate monthEnd = targetMonth.atEndOfMonth();
            
            double monthIncome = incomes.stream()
                    .filter(income -> income.get("date") != null)
                    .filter(income -> income.get("amount") != null)
                    .filter(income -> {
                        LocalDate incomeDate = LocalDate.parse(income.get("date").toString());
                        return !incomeDate.isBefore(monthStart) && !incomeDate.isAfter(monthEnd);
                    })
                    .mapToDouble(income -> Double.parseDouble(income.get("amount").toString()))
                    .sum();
            
            double monthExpense = expenses.stream()
                    .filter(expense -> expense.get("date") != null)
                    .filter(expense -> expense.get("amount") != null)
                    .filter(expense -> {
                        LocalDate expenseDate = LocalDate.parse(expense.get("date").toString());
                        return !expenseDate.isBefore(monthStart) && !expenseDate.isAfter(monthEnd);
                    })
                    .mapToDouble(expense -> Double.parseDouble(expense.get("amount").toString()))
                    .sum();
            
            String monthLabel = targetMonth.getMonth().toString().substring(0, 3) + " " + targetMonth.getYear();
            monthlyComparison.add(Map.of("month", monthLabel, "income", monthIncome, "expense", monthExpense));
        }

        SummaryResponse response = new SummaryResponse();
        response.setTotalIncome(totalIncome);
        response.setTotalExpense(totalExpense);
        response.setBalance(balance);
        response.setCategoryBreakdown(categoryBreakdown);
        response.setMonthlyComparison(monthlyComparison);
        response.setMonthlySpending(monthlySpending);
        response.setTopCategory(topCategory);
        response.setOverspendingAmount(overspendingAmount);
        response.setAdvice(advice);

        log.info("Summary generated successfully for user: {}", email);
        return response;
    }
}
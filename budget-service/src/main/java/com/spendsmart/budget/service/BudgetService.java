package com.spendsmart.budget.service;

import com.spendsmart.budget.dto.BudgetRequest;
import com.spendsmart.budget.dto.BudgetResponse;
import com.spendsmart.budget.entity.Budget;

import java.util.List;

public interface BudgetService {

    Budget addBudget(String userEmail, BudgetRequest request);

    List<BudgetResponse> getBudgets(String userEmail);

    Budget updateBudget(Long id, String userEmail, BudgetRequest request);

    void deleteBudget(Long id, String userEmail);

    void updateSpentAmount(Long userId, Long categoryId, Double amount, String date, String userEmail);
}

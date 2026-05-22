package com.spendsmart.expense.service;

import com.spendsmart.expense.dto.ExpenseRequest;
import com.spendsmart.expense.entity.Expense;

import java.util.List;

public interface ExpenseService {

    Expense addExpense(String userEmail, ExpenseRequest request);

    List<Expense> getExpenses(String userEmail);

    Expense updateExpense(Long id, String userEmail, ExpenseRequest request);

    void deleteExpense(Long id, String userEmail);

    List<Expense> getAllExpenses();

    long getExpenseCount();
}

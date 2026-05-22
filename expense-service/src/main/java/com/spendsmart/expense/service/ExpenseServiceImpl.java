package com.spendsmart.expense.service;

import com.spendsmart.expense.client.BudgetServiceClient;
import com.spendsmart.expense.client.CategoryServiceClient;
import com.spendsmart.expense.client.IncomeServiceClient;
import com.spendsmart.expense.client.NotificationServiceClient;
import com.spendsmart.expense.client.RecurringServiceClient;
import com.spendsmart.expense.dto.CategoryDTO;
import com.spendsmart.expense.dto.ExpenseRequest;
import com.spendsmart.expense.dto.NotificationRequest;
import com.spendsmart.expense.entity.Expense;
import com.spendsmart.expense.repository.ExpenseRepository;
import com.spendsmart.expense.repository.UserBalanceAlertRepository;
import com.spendsmart.expense.entity.UserBalanceAlert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseServiceImpl implements ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final BudgetServiceClient budgetServiceClient;
    private final CategoryServiceClient categoryServiceClient;
    private final IncomeServiceClient incomeServiceClient;
    private final NotificationServiceClient notificationServiceClient;
    private final RecurringServiceClient recurringServiceClient;
    private final UserBalanceAlertRepository userBalanceAlertRepository;

    @Override
    public Expense addExpense(String userEmail, ExpenseRequest request) {
        log.info("Adding expense for user: {}", userEmail);

        Long userId = getUserIdFromHeader();
        Long categoryId = request.getCategoryId();

        // Handle custom category creation
        if (request.getCustomCategoryName() != null && !request.getCustomCategoryName().trim().isEmpty()) {
            try {
                CategoryDTO newCategory = new CategoryDTO();
                newCategory.setName(request.getCustomCategoryName());
                newCategory.setType("EXPENSE");
                CategoryDTO createdCategory = categoryServiceClient.createCategory(userEmail, newCategory);
                categoryId = createdCategory.getId();
                log.info("Created custom category with ID: {}", categoryId);
            } catch (Exception e) {
                log.error("Failed to create custom category: {}", e.getMessage());
                throw new RuntimeException("Failed to create custom category");
            }
        }

        if (categoryId == null) {
            throw new IllegalArgumentException("Category ID is required");
        }

        // Validate category exists
        try {
            categoryServiceClient.getCategoryById(userEmail, categoryId);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid category ID: " + categoryId, e);
        }

        Expense expense = new Expense();
        expense.setUserId(userId);
        expense.setAmount(request.getAmount());
        expense.setCategoryId(categoryId);
        expense.setDescription(request.getDescription());
        expense.setPaymentMethod(request.getPaymentMethod());
        expense.setDate(request.getDate());

        Expense savedExpense = expenseRepository.save(expense);
        log.info("Expense added successfully with ID: {}", savedExpense.getId());

        // Update budget spent amount
        try {
            budgetServiceClient.updateSpentAmount(userId, categoryId, request.getAmount(), request.getDate().toString(), userEmail);
            log.info("Budget spent amount updated for categoryId: {}", categoryId);
        } catch (Exception e) {
            log.error("Failed to update budget spent amount for categoryId: {}, userId: {}, amount: {}", categoryId, userId, request.getAmount(), e);
        }

        // Check for overspending (balance detection) - with spam prevention
        try {
            Double totalIncome = incomeServiceClient.getTotalIncome(userEmail);
            Double totalExpense = getTotalExpenseForUser(userEmail);
            double balance = totalIncome - totalExpense;

            log.info("Balance check - Income: {}, Expense: {}, Balance: {}", totalIncome, totalExpense, balance);

            // Get or create user balance alert tracking
            UserBalanceAlert alert = userBalanceAlertRepository.findByUserId(userId)
                    .orElseGet(() -> {
                        UserBalanceAlert newAlert = new UserBalanceAlert();
                        newAlert.setUserId(userId);
                        newAlert.setIsNegativeBalanceNotified(false);
                        newAlert.setLastBalance(balance);
                        newAlert.setUpdatedAt(LocalDateTime.now());
                        return newAlert;
                    });

            // Trigger notification only when balance becomes negative for the first time
            if (balance < 0 && Boolean.FALSE.equals(alert.getIsNegativeBalanceNotified())) {
                NotificationRequest notificationRequest = new NotificationRequest(
                    "Overspending Alert",
                    "You have exceeded your available balance. Current deficit: ₹" + Math.abs(balance) + ". Review your expenses.",
                    "WARNING",
                    "EXPENSE",
                    false
                );

                try {
                    notificationServiceClient.createNotification(String.valueOf(userId), userEmail, notificationRequest);
                    log.info("Overspending alert notification sent via Feign for user: {}", userEmail);
                } catch (Exception e) {
                    log.error("Failed to send overspending notification via Feign for user: {}", userEmail, e);
                }

                // Mark as notified
                alert.setIsNegativeBalanceNotified(true);
                alert.setLastBalance(balance);
                alert.setUpdatedAt(LocalDateTime.now());
                userBalanceAlertRepository.save(alert);
            }

            // Reset notification flag if balance becomes positive again
            if (balance >= 0 && Boolean.TRUE.equals(alert.getIsNegativeBalanceNotified())) {
                alert.setIsNegativeBalanceNotified(false);
                alert.setLastBalance(balance);
                alert.setUpdatedAt(LocalDateTime.now());
                userBalanceAlertRepository.save(alert);
                log.info("Balance restored to positive for user: {}, resetting notification flag", userEmail);
            }

            // Update last known balance
            if (alert.getId() != null) {
                alert.setLastBalance(balance);
                alert.setUpdatedAt(LocalDateTime.now());
                userBalanceAlertRepository.save(alert);
            }

        } catch (Exception e) {
            log.error("Failed to check balance or send overspending notification", e);
        }

        // Create recurring rule if requested
        if (request.getIsRecurring() != null && request.getIsRecurring()) {
            try {
                Map<String, Object> recurringRuleRequest = new HashMap<>();
                recurringRuleRequest.put("name", request.getDescription() != null ? request.getDescription() : "Recurring Expense");
                recurringRuleRequest.put("type", "EXPENSE");
                recurringRuleRequest.put("amount", request.getAmount());
                recurringRuleRequest.put("categoryId", categoryId);
                recurringRuleRequest.put("frequency", request.getFrequency() != null ? request.getFrequency() : "MONTHLY");
                recurringRuleRequest.put("startDate", request.getStartDate() != null ? request.getStartDate() : request.getDate());
                recurringRuleRequest.put("endDate", request.getEndDate());

                recurringServiceClient.createRecurringRule(userEmail, String.valueOf(userId), recurringRuleRequest);
                log.info("Recurring rule created for expense ID: {}", savedExpense.getId());
            } catch (Exception e) {
                log.error("Failed to create recurring rule for expense ID: {}", savedExpense.getId(), e);
            }
        }

        return savedExpense;
    }

    @Override
    public List<Expense> getExpenses(String userEmail) {
        Long userId = getUserIdFromHeader();
        return expenseRepository.findByUserId(userId);
    }

    // Private method for overspending detection (event-driven, not public API)
    private Double getTotalExpenseForUser(String userEmail) {
        Long userId = getUserIdFromHeader();
        List<Expense> expenses = expenseRepository.findByUserId(userId);
        return expenses.stream().mapToDouble(Expense::getAmount).sum();
    }

    private Long getUserIdFromHeader() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new RuntimeException("Request context not available");
        }
        
        HttpServletRequest request = attributes.getRequest();
        String userIdHeader = request.getHeader("X-User-Id");
        
        if (userIdHeader == null || userIdHeader.isEmpty()) {
            throw new RuntimeException("Missing X-User-Id header. Use API Gateway for proper authentication.");
        }
        
        try {
            return Long.valueOf(userIdHeader);
        } catch (NumberFormatException e) {
            throw new RuntimeException("Invalid X-User-Id header: " + userIdHeader);
        }
    }

    @Override
    public Expense updateExpense(Long id, String userEmail, ExpenseRequest request) {
        log.info("Updating expense {} for user: {}", id, userEmail);

        Long userId = getUserIdFromHeader();

        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found"));

        if (!expense.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to update this expense");
        }

        // Store old values for budget adjustment
        Double oldAmount = expense.getAmount();
        Long oldCategoryId = expense.getCategoryId();

        // Handle custom category creation
        Long categoryId = request.getCategoryId();
        if (request.getCustomCategoryName() != null && !request.getCustomCategoryName().trim().isEmpty()) {
            try {
                CategoryDTO newCategory = new CategoryDTO();
                newCategory.setName(request.getCustomCategoryName());
                newCategory.setType("EXPENSE");
                CategoryDTO createdCategory = categoryServiceClient.createCategory(userEmail, newCategory);
                categoryId = createdCategory.getId();
                log.info("Created custom category with ID: {}", categoryId);
            } catch (Exception e) {
                log.error("Failed to create custom category: {}", e.getMessage());
                throw new RuntimeException("Failed to create custom category");
            }
        }

        if (categoryId == null) {
            throw new IllegalArgumentException("Category ID is required");
        }

        // Validate category exists
        try {
            categoryServiceClient.getCategoryById(userEmail, categoryId);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid category ID: " + categoryId, e);
        }

        // Update expense fields
        expense.setAmount(request.getAmount());
        expense.setCategoryId(categoryId);
        expense.setDescription(request.getDescription());
        expense.setPaymentMethod(request.getPaymentMethod());
        expense.setDate(request.getDate());

        Expense savedExpense = expenseRepository.save(expense);
        log.info("Expense updated successfully with ID: {}", savedExpense.getId());

        // Update budget spent amount (deduct old, add new)
        try {
            budgetServiceClient.updateSpentAmount(userId, oldCategoryId, -oldAmount, expense.getDate().toString(), userEmail);
            budgetServiceClient.updateSpentAmount(userId, categoryId, request.getAmount(), request.getDate().toString(), userEmail);
            log.info("Budget spent amount updated for expense update");
        } catch (Exception e) {
            log.warn("Failed to update budget spent amount: {}", e.getMessage());
        }

        return savedExpense;
    }

    @Override
    public void deleteExpense(Long id, String userEmail) {
        log.info("Deleting expense {} for user: {}", id, userEmail);

        Long userId = getUserIdFromHeader();

        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found"));

        if (!expense.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to delete this expense");
        }

        // Store values for budget adjustment before deletion
        Double amount = expense.getAmount();
        Long categoryId = expense.getCategoryId();

        expenseRepository.delete(expense);
        log.info("Expense deleted successfully with ID: {}", id);

        // Deduct from budget spent amount
        try {
            budgetServiceClient.updateSpentAmount(userId, categoryId, -amount, expense.getDate().toString(), userEmail);
            log.info("Budget spent amount deducted for categoryId: {}", categoryId);
        } catch (Exception e) {
            log.warn("Failed to deduct from budget spent amount: {}", e.getMessage());
        }
    }

    @Override
    public List<Expense> getAllExpenses() {
        return expenseRepository.findAll();
    }

    @Override
    public long getExpenseCount() {
        return expenseRepository.count();
    }

}
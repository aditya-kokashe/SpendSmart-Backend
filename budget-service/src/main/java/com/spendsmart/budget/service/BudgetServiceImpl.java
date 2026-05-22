package com.spendsmart.budget.service;

import com.spendsmart.budget.client.CategoryServiceClient;
import com.spendsmart.budget.client.ExpenseServiceClient;
import com.spendsmart.budget.client.NotificationServiceClient;
import com.spendsmart.budget.dto.BudgetRequest;
import com.spendsmart.budget.dto.BudgetResponse;
import com.spendsmart.budget.dto.CategoryDTO;
import com.spendsmart.budget.dto.NotificationRequest;
import com.spendsmart.budget.entity.Budget;
import com.spendsmart.budget.exception.BudgetException;
import com.spendsmart.budget.repository.BudgetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BudgetServiceImpl implements BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryServiceClient categoryServiceClient;
    private final ExpenseServiceClient expenseServiceClient;
    private final NotificationServiceClient notificationServiceClient;

    @Override
    @Transactional
    public Budget addBudget(String userEmail, BudgetRequest request) {
        log.info("Adding budget for user: {}", userEmail);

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

        // Set default time period to current month if not provided
        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : YearMonth.now().atDay(1);
        LocalDate endDate = request.getEndDate() != null ? request.getEndDate() : YearMonth.now().atEndOfMonth();

        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setName(request.getName());
        budget.setAmount(request.getAmount());
        budget.setCategoryId(categoryId);
        budget.setAlertThreshold(request.getAlertThreshold() != null ? request.getAlertThreshold() : request.getAmount() * 0.8);
        budget.setStartDate(startDate);
        budget.setEndDate(endDate);
        budget.setSpent(0.0);
        budget.setCreatedAt(java.time.LocalDateTime.now());
        budget.setUpdatedAt(java.time.LocalDateTime.now());
        budget.setActive(true);

        // Initial sync with existing expenses for the period
        try {
            List<ExpenseServiceClient.ExpenseDTO> expenses = expenseServiceClient.getExpensesByUserAndCategory(
                userId, categoryId, startDate, endDate, userEmail);
            
            double totalSpent = expenses.stream()
                .mapToDouble(ExpenseServiceClient.ExpenseDTO::getAmount)
                .sum();
            
            budget.setSpent(totalSpent);
            log.info("Initial budget sync: found {} expenses totaling {} for period {} to {}", 
                expenses.size(), totalSpent, startDate, endDate);
        } catch (Exception e) {
            log.warn("Failed to sync initial expenses for budget, starting with 0 spent: {}", e.getMessage());
            budget.setSpent(0.0);
        }

        Budget savedBudget = budgetRepository.save(budget);
        log.info("Budget added successfully with ID: {}", savedBudget.getId());

        return savedBudget;
    }

    @Override
    public List<BudgetResponse> getBudgets(String userEmail) {
        log.info("Retrieving budgets for user: {}", userEmail);
        Long userId = getUserIdFromHeader();
        
        // Get all active budgets for user (not filtered by current date)
        List<Budget> budgets = budgetRepository.findByUserId(userId).stream()
                .filter(budget -> Boolean.TRUE.equals(budget.getActive()))
                .collect(Collectors.toList());

        // Fetch categories for mapping
        List<CategoryDTO> categories = categoryServiceClient.getCategories(userEmail);
        Map<Long, String> categoryMap = categories.stream()
                .collect(Collectors.toMap(CategoryDTO::getId, CategoryDTO::getName));

        // Convert to BudgetResponse with calculated fields
        return budgets.stream().map(budget -> {
            BudgetResponse response = new BudgetResponse();
            response.setId(budget.getId());
            response.setName(budget.getName());
            response.setAmount(budget.getAmount());
            response.setSpent(budget.getSpent());
            response.setCategoryId(budget.getCategoryId());
            response.setAlertThreshold(budget.getAlertThreshold());
            response.setCategoryName(categoryMap.getOrDefault(budget.getCategoryId(), "Unknown"));
            response.setStartDate(budget.getStartDate());
            response.setEndDate(budget.getEndDate());

            // Calculate percentage with safety checks
            double budgetAmount = budget.getAmount() != null ? budget.getAmount() : 0.0;
            double spentAmount = budget.getSpent() != null ? budget.getSpent() : 0.0;
            double percentage = budgetAmount > 0 ? (spentAmount / budgetAmount) * 100 : 0;
            
            // Ensure percentage is not negative
            percentage = Math.max(0.0, percentage);
            
            response.setPercentageUsed(percentage);

            // Fixed alert calculation logic - compare spent percentage with alert threshold percentage
            double alertThresholdPercentage = (budget.getAlertThreshold() / budgetAmount) * 100;
            
            // Determine status and color with corrected logic
            if (percentage > 100) {
                response.setStatus("OVERSPENT");
                response.setStatusColor("red");
            } else if (percentage >= 100) {
                response.setStatus("EXCEEDED");
                response.setStatusColor("red");
            } else if (percentage >= alertThresholdPercentage) {
                response.setStatus("WARNING");
                response.setStatusColor("orange");
            } else {
                response.setStatus("SAFE");
                response.setStatusColor("green");
            }

            return response;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Budget updateBudget(Long id, String userEmail, BudgetRequest request) {
        log.info("Updating budget {} for user: {}", id, userEmail);

        Budget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new BudgetException("Budget not found"));

        Long userId = getUserIdFromHeader();
        if (!budget.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to update this budget");
        }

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

        budget.setName(request.getName());
        budget.setAmount(request.getAmount());
        budget.setCategoryId(categoryId);
        budget.setAlertThreshold(request.getAlertThreshold() != null ? request.getAlertThreshold() : budget.getAlertThreshold());
        budget.setUpdatedAt(java.time.LocalDateTime.now());

        Budget updatedBudget = budgetRepository.save(budget);
        log.info("Budget updated successfully with ID: {}", id);

        return updatedBudget;
    }

    @Override
    @Transactional
    public void deleteBudget(Long id, String userEmail) {
        log.info("Deleting budget {} for user: {}", id, userEmail);

        Budget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new BudgetException("Budget not found"));

        Long userId = getUserIdFromHeader();
        if (!budget.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to delete this budget");
        }

        budgetRepository.delete(budget);
        log.info("Budget deleted successfully with ID: {}", id);
    }

    @Override
    @Transactional
    public void updateSpentAmount(Long userId, Long categoryId, Double amount, String date, String userEmail) {
        log.info("Updating spent amount for user: {}, categoryId: {}, amount: {}, date: {}", userId, categoryId, amount, date);

        LocalDate expenseDate;
        try {
            expenseDate = LocalDate.parse(date);
        } catch (Exception e) {
            log.error("Invalid date format provided: {}. Expected format: yyyy-MM-dd", date);
            throw new IllegalArgumentException("Invalid date format: " + date + ". Expected format: yyyy-MM-dd");
        }

        List<Budget> budgets = budgetRepository.findActiveBudgetsByUserIdAndDate(userId, expenseDate);
        log.info("Found {} active budgets for user: {} on date: {}", budgets.size(), userId, expenseDate);

        boolean budgetFound = false;
        for (Budget budget : budgets) {
            log.debug("Checking budget ID: {}, categoryId: {}, requested categoryId: {}", budget.getId(), budget.getCategoryId(), categoryId);
            if (categoryId.equals(budget.getCategoryId())) {
                budgetFound = true;
                double currentSpent = budget.getSpent() != null ? budget.getSpent() : 0.0;
                double newSpent = currentSpent + amount;

                // Ensure spent amount never goes negative
                newSpent = Math.max(0.0, newSpent);

                budget.setSpent(newSpent);
                budget.setUpdatedAt(java.time.LocalDateTime.now());

                // Check budget completion percentage with corrected calculation
                double budgetAmount = budget.getAmount() != null ? budget.getAmount() : 0.0;
                double budgetPercentage = budgetAmount > 0 ? (newSpent / budgetAmount) * 100 : 0;
                budgetPercentage = Math.max(0.0, budgetPercentage);

                // Calculate alert threshold percentage
                double alertThresholdPercentage = (budget.getAlertThreshold() / budgetAmount) * 100;

                // Send notification at 80% completion (only once)
                if (budgetPercentage >= alertThresholdPercentage && Boolean.FALSE.equals(budget.getIsEightyPercentNotified())) {
                    log.info("Budget reached alert threshold ({}%) for budget ID: {}", Math.round(budgetPercentage), budget.getId());

                    sendNotification(userId, userEmail, 
                        "Budget Alert", 
                        "Budget '" + budget.getName() + "' has reached " + Math.round(alertThresholdPercentage) + "%! Spent: $" + String.format("%.2f", newSpent) + " of $" + String.format("%.2f", budgetAmount) + " (" + Math.round(budgetPercentage) + "%)",
                        "WARNING",
                        expenseDate.atStartOfDay());

                    budget.setIsEightyPercentNotified(true);
                }

                // Send notification when budget reaches 100% (only once)
                if (budgetPercentage >= 100.0 && Boolean.FALSE.equals(budget.getIsHundredPercentNotified())) {
                    log.info("Budget reached 100% for budget ID: {}", budget.getId());

                    sendNotification(userId, userEmail, 
                        "Budget Limit Reached", 
                        "Budget '" + budget.getName() + "' has been fully utilized! Spent: $" + String.format("%.2f", newSpent) + " of $" + String.format("%.2f", budgetAmount) + " (" + Math.round(budgetPercentage) + "%)",
                        "ERROR",
                        expenseDate.atStartOfDay());

                    budget.setIsHundredPercentNotified(true);
                }

                // NEW: Send overspending alert when budget exceeds 100% (only once)
                if (budgetPercentage > 100.0 && Boolean.FALSE.equals(budget.getIsOverspentNotified())) {
                    log.info("Budget is overspent ({}%) for budget ID: {}", Math.round(budgetPercentage), budget.getId());

                    sendNotification(userId, userEmail, 
                        "Budget Overspending Alert", 
                        "Budget '" + budget.getName() + "' is overspent by " + Math.round(budgetPercentage - 100) + "%! Spent: $" + String.format("%.2f", newSpent) + " of $" + String.format("%.2f", budgetAmount) + " (" + Math.round(budgetPercentage) + "%)",
                        "CRITICAL",
                        expenseDate.atStartOfDay());

                    budget.setIsOverspentNotified(true);
                }

                budgetRepository.save(budget);
                log.info("Updated spent amount for budget ID: {} from {} to {}", budget.getId(), currentSpent, newSpent);
                break;
            }
        }

        if (!budgetFound) {
            log.warn("No active budget found for categoryId: {} and userId: {} on date: {}. Budget will not be updated.", categoryId, userId, expenseDate);
        }
    }

    private void sendNotification(Long userId, String userEmail, String title, String message, String type, LocalDateTime budgetExceededDate) {
        try {
            NotificationRequest notificationRequest = new NotificationRequest();
            notificationRequest.setTitle(title);
            notificationRequest.setMessage(message);
            notificationRequest.setType(type);
            notificationRequest.setCategory("BUDGET");
            notificationRequest.setIsRead(false);
            notificationRequest.setCreatedAt(budgetExceededDate);

            notificationServiceClient.createNotification(String.valueOf(userId), userEmail, notificationRequest);
            log.info("Notification sent via Feign client: {}", title);
        } catch (Exception e) {
            log.error("Failed to send notification via Feign client: {}", e.getMessage());
            // Don't rethrow - budget update should succeed even if notification fails
        }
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
}

package com.spendsmart.income.service;

import com.spendsmart.income.client.CategoryServiceClient;
import com.spendsmart.income.client.RecurringServiceClient;
import com.spendsmart.income.dto.CategoryDTO;
import com.spendsmart.income.dto.IncomeRequest;
import com.spendsmart.income.entity.Income;
import com.spendsmart.income.repository.IncomeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class IncomeServiceImpl implements IncomeService {

    private final IncomeRepository incomeRepository;
    private final CategoryServiceClient categoryServiceClient;
    private final RecurringServiceClient recurringServiceClient;

    @Override
    public Income addIncome(String userEmail, IncomeRequest request) {
        log.info("Adding income for user: {}", userEmail);

        Long userId = getUserIdFromHeader();
        Long categoryId = request.getCategoryId();

        // Handle custom category creation
        if (request.getCustomCategoryName() != null && !request.getCustomCategoryName().trim().isEmpty()) {
            try {
                CategoryDTO newCategory = new CategoryDTO();
                newCategory.setName(request.getCustomCategoryName());
                newCategory.setType("INCOME");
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

        Income income = new Income();
        income.setUserId(userId);
        income.setAmount(request.getAmount());
        income.setCategoryId(categoryId);
        income.setSource(request.getSource());
        income.setDescription(request.getDescription());
        income.setIsRecurring(request.getIsRecurring() != null ? request.getIsRecurring() : false);
        income.setDate(request.getDate());

        Income savedIncome = incomeRepository.save(income);
        log.info("Income added successfully with ID: {}", savedIncome.getId());

        // Create recurring rule if requested
        if (request.getIsRecurring() != null && request.getIsRecurring()) {
            try {
                Map<String, Object> recurringRuleRequest = new HashMap<>();
                recurringRuleRequest.put("name", request.getDescription() != null ? request.getDescription() : "Recurring Income");
                recurringRuleRequest.put("type", "INCOME");
                recurringRuleRequest.put("amount", request.getAmount());
                recurringRuleRequest.put("categoryId", categoryId);
                recurringRuleRequest.put("frequency", request.getFrequency() != null ? request.getFrequency() : "MONTHLY");
                recurringRuleRequest.put("startDate", request.getStartDate() != null ? request.getStartDate() : request.getDate());
                recurringRuleRequest.put("endDate", request.getEndDate());

                recurringServiceClient.createRecurringRule(userEmail, String.valueOf(userId), recurringRuleRequest);
                log.info("Recurring rule created for income ID: {}", savedIncome.getId());
            } catch (Exception e) {
                log.error("Failed to create recurring rule for income ID: {}", savedIncome.getId(), e);
            }
        }

        return savedIncome;
    }

    @Override
    public List<Income> getIncomes(String userEmail) {
        Long userId = getUserIdFromHeader();
        return incomeRepository.findByUserId(userId);
    }

    @Override
    public Double getTotalIncome(String userEmail) {
        Long userId = getUserIdFromHeader();
        List<Income> incomes = incomeRepository.findByUserId(userId);
        return incomes.stream().mapToDouble(Income::getAmount).sum();
    }

    @Override
    public Income updateIncome(Long id, String userEmail, IncomeRequest request) {
        log.info("Updating income {} for user: {}", id, userEmail);

        Long userId = getUserIdFromHeader();

        Income income = incomeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Income not found"));

        if (!income.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to update this income");
        }

        // Handle custom category creation
        Long categoryId = request.getCategoryId();
        if (request.getCustomCategoryName() != null && !request.getCustomCategoryName().trim().isEmpty()) {
            try {
                CategoryDTO newCategory = new CategoryDTO();
                newCategory.setName(request.getCustomCategoryName());
                newCategory.setType("INCOME");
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

        // Update income fields
        income.setAmount(request.getAmount());
        income.setCategoryId(categoryId);
        income.setSource(request.getSource());
        income.setDescription(request.getDescription());
        income.setIsRecurring(request.getIsRecurring() != null ? request.getIsRecurring() : false);
        income.setDate(request.getDate());

        Income savedIncome = incomeRepository.save(income);
        log.info("Income updated successfully with ID: {}", savedIncome.getId());

        return savedIncome;
    }

    @Override
    public void deleteIncome(Long id, String userEmail) {
        log.info("Deleting income {} for user: {}", id, userEmail);

        Long userId = getUserIdFromHeader();

        Income income = incomeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Income not found"));

        if (!income.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to delete this income");
        }

        incomeRepository.delete(income);
        log.info("Income deleted successfully with ID: {}", id);
    }

    @Override
    public List<Income> getAllIncomes() {
        return incomeRepository.findAll();
    }

    @Override
    public long getIncomeCount() {
        return incomeRepository.count();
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
package com.spendsmart.budget.controller;

import com.spendsmart.budget.dto.BudgetRequest;
import com.spendsmart.budget.dto.BudgetResponse;
import com.spendsmart.budget.entity.Budget;
import com.spendsmart.budget.service.BudgetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/budgets")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Budget Management", description = "APIs for managing budgets")
@SecurityRequirement(name = "bearerAuth")
public class BudgetController {

    private final BudgetService budgetService;

    private void validateEmailHeader(String email) {
        if (email == null || email.isEmpty()) {
            log.error("Missing X-User-Email header");
            throw new IllegalArgumentException("Missing X-User-Email header. Use API Gateway or provide header manually (e.g., user@example.com)");
        }
    }

    @PostMapping
    @Operation(summary = "Create a new budget")
    public Budget createBudget(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @Valid @RequestBody BudgetRequest request) {

        validateEmailHeader(email);
        log.info("Creating budget for user: {}", email);
        return budgetService.addBudget(email, request);
    }

    @GetMapping
    @Operation(summary = "Get all budgets for user")
    public List<BudgetResponse> getBudgets(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateEmailHeader(email);
        log.info("Retrieving budgets for user: {}", email);
        return budgetService.getBudgets(email);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update budget")
    public Budget updateBudget(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id,
            @Valid @RequestBody BudgetRequest request) {

        validateEmailHeader(email);
        log.info("Updating budget {} for user: {}", id, email);
        return budgetService.updateBudget(id, email, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete budget")
    public void deleteBudget(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id) {

        validateEmailHeader(email);
        log.info("Deleting budget {} for user: {}", id, email);
        budgetService.deleteBudget(id, email);
    }

    @PutMapping("/update-spent/{userId}/{categoryId}/{amount}/{date}")
    @Operation(summary = "Update spent amount for budget")
    public void updateSpentAmount(
            @PathVariable Long userId,
            @PathVariable Long categoryId,
            @PathVariable Double amount,
            @PathVariable String date,
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email) {

        validateEmailHeader(email);
        log.info("Updating spent amount for user: {}, category: {}, amount: {}, date: {}", userId, categoryId, amount, date);
        budgetService.updateSpentAmount(userId, categoryId, amount, date, email);
    }
}
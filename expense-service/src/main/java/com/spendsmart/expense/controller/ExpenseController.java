package com.spendsmart.expense.controller;

import com.spendsmart.expense.dto.ExpenseRequest;
import com.spendsmart.expense.dto.ExpenseDTO;
import com.spendsmart.expense.entity.Expense;
import com.spendsmart.expense.service.ExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Expense Management", description = "APIs for managing expenses")
@SecurityRequirement(name = "bearerAuth")
public class ExpenseController {

    private final ExpenseService expenseService;

    private void validateEmailHeader(String email) {
        if (email == null || email.isEmpty()) {
            log.error("Missing X-User-Email header");
            throw new RuntimeException("Missing X-User-Email header. Use API Gateway or provide header manually (e.g., user@example.com)");
        }
    }

    @PostMapping
    @Operation(summary = "Create a new expense")
    public Expense addExpense(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @Valid @RequestBody ExpenseRequest request) {

        validateEmailHeader(email);
        log.info("Creating expense for user: {}", email);
        return expenseService.addExpense(email, request);
    }

    @GetMapping
    @Operation(summary = "Get all expenses for user")
    public List<Expense> getExpenses(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateEmailHeader(email);
        log.info("Retrieving expenses for user: {}", email);
        return expenseService.getExpenses(email);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing expense")
    public Expense updateExpense(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request) {

        validateEmailHeader(email);
        log.info("Updating expense {} for user: {}", id, email);
        return expenseService.updateExpense(id, email, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an expense")
    public void deleteExpense(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id) {

        validateEmailHeader(email);
        expenseService.deleteExpense(id, email);
    }

    //ADMIN: Get all expenses (all users)
    @GetMapping("/admin/all")
    @Operation(summary = "Get all expenses (admin only)")
    public List<ExpenseDTO> getAllExpenses(
            @Parameter(description = "User role (required: ADMIN)", example = "ADMIN")
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        if (role == null || !"ADMIN".equals(role)) {
            log.error("Access denied for role: {}", role);
            throw new SecurityException("Access denied: ADMIN role required");
        }

        return expenseService.getAllExpenses().stream().map(this::convertToDTO).toList();
    }

    @GetMapping("/admin/count")
    @Operation(summary = "Get expense count (admin only)")
    public long getExpenseCount(
            @Parameter(description = "User role (required: ADMIN)", example = "ADMIN")
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        if (role == null || !"ADMIN".equals(role)) {
            log.error("Access denied for role: {}", role);
            throw new SecurityException("Access denied: ADMIN role required");
        }

        return expenseService.getExpenseCount();
    }

    private ExpenseDTO convertToDTO(Expense expense) {
        ExpenseDTO dto = new ExpenseDTO();
        dto.setId(expense.getId());
        dto.setUserId(expense.getUserId());
        dto.setAmount(expense.getAmount());
        dto.setDescription(expense.getDescription());
        dto.setDate(expense.getDate() != null ? expense.getDate().atStartOfDay() : null);
        dto.setStatus("ACTIVE");
        return dto;
    }

}
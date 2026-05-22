package com.spendsmart.income.controller;

import com.spendsmart.income.dto.IncomeRequest;
import com.spendsmart.income.dto.IncomeDTO;
import com.spendsmart.income.entity.Income;
import com.spendsmart.income.service.IncomeService;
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
@RequestMapping("/api/incomes")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Income Management", description = "APIs for managing incomes")
@SecurityRequirement(name = "bearerAuth")
public class IncomeController {

    private final IncomeService incomeService;

    private void validateEmailHeader(String email) {
        if (email == null || email.isEmpty()) {
            log.error("Missing X-User-Email header");
            throw new RuntimeException("Missing X-User-Email header. Use API Gateway or provide header manually (e.g., user@example.com)");
        }
    }

    @PostMapping
    @Operation(summary = "Create a new income")
    public Income addIncome(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @Valid @RequestBody IncomeRequest request) {

        validateEmailHeader(email);
        log.info("Creating income for user: {}", email);
        return incomeService.addIncome(email, request);
    }

    @GetMapping
    @Operation(summary = "Get all incomes for user")
    public List<Income> getIncomes(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateEmailHeader(email);
        log.info("Retrieving incomes for user: {}", email);
        return incomeService.getIncomes(email);
    }

    @GetMapping("/total")
    @Operation(summary = "Get total income for user")
    public Double getTotalIncome(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateEmailHeader(email);
        log.info("Retrieving total income for user: {}", email);
        return incomeService.getTotalIncome(email);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing income")
    public Income updateIncome(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id,
            @Valid @RequestBody IncomeRequest request) {

        validateEmailHeader(email);
        log.info("Updating income {} for user: {}", id, email);
        return incomeService.updateIncome(id, email, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an income")
    public void deleteIncome(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id) {

        validateEmailHeader(email);
        incomeService.deleteIncome(id, email);
    }

    // ADMIN: Get all incomes
    @GetMapping("/admin/all")
    @Operation(summary = "Get all incomes (admin only)")
    public List<IncomeDTO> getAllIncomes(
            @Parameter(description = "User role (required: ADMIN)", example = "ADMIN")
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        if (role == null || !"ADMIN".equals(role)) {
            log.error("Access denied for role: {}", role);
            throw new SecurityException("Access denied: ADMIN role required");
        }

        return incomeService.getAllIncomes().stream().map(this::convertToDTO).toList();
    }

    // ADMIN: Count
    @GetMapping("/admin/count")
    @Operation(summary = "Get income count (admin only)")
    public long getIncomeCount(
            @Parameter(description = "User role (required: ADMIN)", example = "ADMIN")
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        if (role == null || !"ADMIN".equals(role)) {
            log.error("Access denied for role: {}", role);
            throw new SecurityException("Access denied: ADMIN role required");
        }

        return incomeService.getIncomeCount();
    }

    private IncomeDTO convertToDTO(Income income) {
        IncomeDTO dto = new IncomeDTO();
        dto.setId(income.getId());
        dto.setUserId(income.getUserId());
        dto.setAmount(income.getAmount());
        dto.setSource(income.getSource());
        dto.setDescription(income.getDescription());
        dto.setDate(income.getDate() != null ? income.getDate().atStartOfDay() : null);
        dto.setStatus("ACTIVE");
        return dto;
    }
}
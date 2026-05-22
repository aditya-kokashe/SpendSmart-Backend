package com.spendsmart.recurring.controller;

import com.spendsmart.recurring.dto.RecurringRuleRequest;
import com.spendsmart.recurring.entity.RecurringRule;
import com.spendsmart.recurring.service.RecurringRuleService;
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
@RequestMapping("/api/recurring")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Recurring Management", description = "APIs for managing recurring rules")
@SecurityRequirement(name = "bearerAuth")
public class RecurringController {

    private final RecurringRuleService recurringRuleService;

    private void validateEmailHeader(String email) {
        if (email == null || email.isEmpty()) {
            log.error("Missing X-User-Email header");
            throw new RuntimeException("Missing X-User-Email header. Use API Gateway or provide header manually (e.g., user@example.com)");
        }
    }

    private Long getUserIdFromHeader(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            log.error("Missing X-User-Id header");
            throw new RuntimeException("Missing X-User-Id header. Use API Gateway or provide header manually");
        }
        try {
            return Long.parseLong(userId);
        } catch (NumberFormatException e) {
            log.error("Invalid X-User-Id header: {}", userId);
            throw new RuntimeException("Invalid X-User-Id header format");
        }
    }

    @PostMapping
    @Operation(summary = "Create a new recurring rule")
    public RecurringRule createRecurringRule(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @Valid @RequestBody RecurringRuleRequest request) {

        validateEmailHeader(email);
        Long parsedUserId = getUserIdFromHeader(userId);
        log.info("Creating recurring rule for user: {} (ID: {})", email, parsedUserId);
        return recurringRuleService.addRecurringRule(email, parsedUserId, request);
    }

    @GetMapping
    @Operation(summary = "Get all recurring rules for user")
    public List<RecurringRule> getRecurringRules(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateEmailHeader(email);
        Long parsedUserId = getUserIdFromHeader(userId);
        log.info("Retrieving recurring rules for user: {} (ID: {})", email, parsedUserId);
        return recurringRuleService.getRecurringRules(parsedUserId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update recurring rule")
    public RecurringRule updateRecurringRule(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id,
            @Valid @RequestBody RecurringRuleRequest request) {

        validateEmailHeader(email);
        Long parsedUserId = getUserIdFromHeader(userId);
        log.info("Updating recurring rule {} for user: {} (ID: {})", id, email, parsedUserId);
        return recurringRuleService.updateRecurringRule(id, parsedUserId, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete recurring rule")
    public void deleteRecurringRule(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable Long id) {

        validateEmailHeader(email);
        Long parsedUserId = getUserIdFromHeader(userId);
        log.info("Deleting recurring rule {} for user: {} (ID: {})", id, email, parsedUserId);
        recurringRuleService.deleteRecurringRule(id, parsedUserId);
    }
}

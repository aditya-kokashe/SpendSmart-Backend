package com.spendsmart.summary.controller;

import com.spendsmart.summary.dto.SummaryResponse;
import com.spendsmart.summary.service.SummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/summary")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Summary Management", description = "APIs for financial summary")
@SecurityRequirement(name = "bearerAuth")
public class SummaryController {

    private final SummaryService summaryService;

    private void validateHeaders(String email, String userId) {
        if (email == null || email.isEmpty()) {
            log.error("Missing X-User-Email header");
            throw new RuntimeException("Missing X-User-Email header. Use API Gateway or provide header manually (e.g., user@example.com)");
        }
        if (userId == null || userId.isEmpty()) {
            log.error("Missing X-User-Id header");
            throw new RuntimeException("Missing X-User-Id header. Use API Gateway or provide header manually (e.g., 1)");
        }
    }

    @GetMapping
    @Operation(summary = "Get financial summary for user")
    public SummaryResponse getSummary(
            @Parameter(description = "User email (required: use API Gateway or provide manually)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @Parameter(description = "User ID (required: use API Gateway or provide manually)", example = "1")
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        validateHeaders(email, userId);
        log.info("Retrieving summary for user: {}", email);
        return summaryService.getSummary(email, userId);
    }
}
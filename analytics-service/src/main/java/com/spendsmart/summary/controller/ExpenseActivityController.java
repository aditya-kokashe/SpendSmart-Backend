package com.spendsmart.summary.controller;

import com.spendsmart.summary.dto.ExpenseActivityEvent;
import com.spendsmart.summary.entity.ExpenseActivityLog;
import com.spendsmart.summary.messaging.ExpenseActivityPublisher;
import com.spendsmart.summary.service.ExpenseActivityLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Analytics Events", description = "Endpoints for analytics message flow")
@SecurityRequirement(name = "bearerAuth")
public class ExpenseActivityController {

    private final ExpenseActivityPublisher publisher;
    private final ExpenseActivityLogService activityLogService;

    private void validateEmailHeader(String email) {
        if (email == null || email.isEmpty()) {
            log.error("Missing X-User-Email header");
            throw new RuntimeException("Missing X-User-Email header. Use API Gateway or provide header manually (e.g., user@example.com)");
        }
    }

    @PostMapping("/activity-events")
    @Operation(summary = "Publish an expense activity event to RabbitMQ")
    public void publishExpenseActivity(
            @Parameter(description = "User email (required)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @RequestBody ExpenseActivityEvent event) {
        validateEmailHeader(email);
        event.setUserEmail(email);
        publisher.publishExpenseActivity(event);
    }

    @GetMapping("/activity-logs")
    @Operation(summary = "Get expense activity logs")
    public List<ExpenseActivityLog> getActivityLogs(
            @Parameter(description = "User email (required)", example = "user@example.com")
            @RequestHeader(value = "X-User-Email", required = false) String email) {
        validateEmailHeader(email);
        return activityLogService.getActivityLogs(email);
    }
}

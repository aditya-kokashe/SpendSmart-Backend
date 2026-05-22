package com.spendsmart.recurring.service;

import com.spendsmart.recurring.client.ExpenseServiceClient;
import com.spendsmart.recurring.client.IncomeServiceClient;
import com.spendsmart.recurring.client.NotificationServiceClient;
import com.spendsmart.recurring.dto.RecurringRuleRequest;
import com.spendsmart.recurring.entity.RecurringRule;
import com.spendsmart.recurring.entity.RecurringSchedule;
import com.spendsmart.recurring.exception.RecurringException;
import com.spendsmart.recurring.repository.RecurringRuleRepository;
import com.spendsmart.recurring.repository.RecurringScheduleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecurringRuleServiceImpl implements RecurringRuleService {

    private final RecurringRuleRepository recurringRuleRepository;
    private final RecurringScheduleRepository recurringScheduleRepository;
    private final IncomeServiceClient incomeServiceClient;
    private final ExpenseServiceClient expenseServiceClient;
    private final NotificationServiceClient notificationServiceClient;

    @Override
    @Transactional
    public RecurringRule addRecurringRule(String userEmail, Long userId, RecurringRuleRequest request) {
        log.info("Adding recurring rule for user: {} (ID: {})", userEmail, userId);

        RecurringRule recurringRule = new RecurringRule();
        recurringRule.setUserId(userId);
        recurringRule.setUserEmail(userEmail); // Store email for scheduled task
        recurringRule.setName(request.getName());
        recurringRule.setType(request.getType());
        recurringRule.setAmount(request.getAmount());
        recurringRule.setCategoryId(request.getCategoryId());
        recurringRule.setFrequency(request.getFrequency());
        recurringRule.setStartDate(request.getStartDate() != null ? request.getStartDate() : LocalDate.now());
        recurringRule.setNextDate((request.getStartDate() != null ? request.getStartDate() : LocalDate.now()).atStartOfDay());
        recurringRule.setEndDate(request.getEndDate());
        recurringRule.setLastExecutionDate(null);
        recurringRule.setActive(true);
        recurringRule.setCreatedAt(LocalDateTime.now());

        RecurringRule savedRule = recurringRuleRepository.save(recurringRule);
        log.info("Recurring rule added successfully with ID: {}", savedRule.getId());

        return savedRule;
    }

    @Override
    public List<RecurringRule> getRecurringRules(Long userId) {
        log.info("Retrieving recurring rules for user ID: {}", userId);
        return recurringRuleRepository.findByUserId(userId);
    }

    @Override
    @Transactional
    public RecurringRule updateRecurringRule(Long id, Long userId, RecurringRuleRequest request) {
        log.info("Updating recurring rule {} for user ID: {}", id, userId);

        RecurringRule recurringRule = recurringRuleRepository.findById(id)
                .orElseThrow(() -> new RecurringException("Recurring rule not found"));

        if (!recurringRule.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to update this recurring rule");
        }

        recurringRule.setName(request.getName());
        recurringRule.setType(request.getType());
        recurringRule.setAmount(request.getAmount());
        recurringRule.setCategoryId(request.getCategoryId());
        recurringRule.setFrequency(request.getFrequency());
        recurringRule.setEndDate(request.getEndDate());

        RecurringRule updatedRule = recurringRuleRepository.save(recurringRule);
        log.info("Recurring rule updated successfully with ID: {}", id);

        return updatedRule;
    }

    @Override
    @Transactional
    public void deleteRecurringRule(Long id, Long userId) {
        log.info("Deleting recurring rule {} for user ID: {}", id, userId);

        RecurringRule recurringRule = recurringRuleRepository.findById(id)
                .orElseThrow(() -> new RecurringException("Recurring rule not found"));

        if (!recurringRule.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized to delete this recurring rule");
        }

        recurringRuleRepository.delete(recurringRule);
        log.info("Recurring rule deleted successfully with ID: {}", id);
    }

    @Scheduled(cron = "0 0 0 * * ?") // Run daily at midnight
    @Transactional
    public void processRecurringRules() {
        log.info("Processing recurring rules - Started at: {}", LocalDateTime.now());

        List<RecurringRule> activeRules = recurringRuleRepository.findByActive(true);
        
        for (RecurringRule rule : activeRules) {
            try {
                // Check if rule has expired
                if (rule.getEndDate() != null && LocalDate.now().isAfter(rule.getEndDate())) {
                    log.info("Recurring rule {} has expired, deactivating", rule.getId());
                    rule.setActive(false);
                    recurringRuleRepository.save(rule);
                    continue;
                }

                // Check if it's time to execute
                if (rule.getNextDate().isBefore(LocalDateTime.now()) || rule.getNextDate().isEqual(LocalDateTime.now())) {
                    log.info("Processing recurring rule ID: {} for user: {}", rule.getId(), rule.getUserId());
                    
                    // Duplicate prevention: check if already executed
                    if (rule.getLastExecutionDate() != null && rule.getLastExecutionDate().isAfter(rule.getNextDate().minusMinutes(1))) {
                        log.warn("Skipping recurring rule {} - already executed at {}", rule.getId(), rule.getLastExecutionDate());
                        updateNextDate(rule);
                        recurringRuleRepository.save(rule);
                        continue;
                    }
                    
                    // Get user email for service calls (stored in entity)
                    String userEmail = rule.getUserEmail();
                    
                    // Create execution record
                    RecurringSchedule schedule = new RecurringSchedule();
                    schedule.setUserEmail(userEmail);
                    schedule.setRecurringRuleId(rule.getId());
                    schedule.setTaskName(rule.getName());
                    schedule.setTaskType(rule.getType() + "_CREATION");
                    schedule.setScheduledDate(rule.getNextDate().toLocalDate().toString());
                    schedule.setScheduledTime(rule.getNextDate().toLocalTime().toString());
                    schedule.setStatus("PENDING");
                    schedule.setRetryCount(0);
                    schedule.setIsAutoGenerated(true);
                    schedule = recurringScheduleRepository.save(schedule);
                    

                    try {
                        //Create transaction based on type
                        if ("INCOME".equals(rule.getType())) {
                            createIncomeTransaction(rule, userEmail);
                        } else if ("EXPENSE".equals(rule.getType())) {
                            createExpenseTransaction(rule, userEmail);
                        }
                        
                        //Update execution record to success
                        schedule.setStatus("COMPLETED");
                        schedule.setExecutionResult("SUCCESS");
                        schedule.setLastExecutionDate(LocalDateTime.now().toString());
                        recurringScheduleRepository.save(schedule);
                        
                        //Send success notification
                        sendNotification(rule.getUserId(), rule.getUserEmail(), rule.getName(), rule.getType(), "SUCCESS", null);
                        
                        //Update execution date
                        rule.setLastExecutionDate(LocalDateTime.now());
                        
                        //Update next date based on frequency
                        updateNextDate(rule);
                        
                        recurringRuleRepository.save(rule);
                        log.info("Recurring rule {} processed successfully", rule.getId());
                    } catch (Exception e) {
                        //Update execution record to failed
                        schedule.setStatus("FAILED");
                        schedule.setExecutionResult("FAILED");
                        schedule.setErrorMessage(e.getMessage());
                        schedule.setLastExecutionDate(LocalDateTime.now().toString());
                        recurringScheduleRepository.save(schedule);
                        
                        //Send failure notification
                        sendNotification(rule.getUserId(), rule.getUserEmail(), rule.getName(), rule.getType(), "FAILED", e.getMessage());
                        
                        log.error("Failed to process recurring rule {}: {}", rule.getId(), e.getMessage(), e);
                    }
                }
            } catch (Exception e) {
                log.error("Unexpected error processing recurring rule {}: {}", rule.getId(), e.getMessage(), e);
            }
        }
        
        log.info("Processing recurring rules - Completed at: {}", LocalDateTime.now());
    }


    private void createIncomeTransaction(RecurringRule rule, String userEmail) {
        Map<String, Object> incomeRequest = new HashMap<>();
        incomeRequest.put("amount", rule.getAmount());
        incomeRequest.put("categoryId", rule.getCategoryId());
        incomeRequest.put("source", rule.getName());
        incomeRequest.put("description", "Recurring: " + rule.getName());
        incomeRequest.put("isRecurring", true);
        incomeRequest.put("date", LocalDate.now());
        
        incomeServiceClient.createIncome(incomeRequest, String.valueOf(rule.getUserId()), userEmail);
        log.info("Created income transaction for rule ID: {}", rule.getId());
    }

    private void createExpenseTransaction(RecurringRule rule, String userEmail) {
        Map<String, Object> expenseRequest = new HashMap<>();
        expenseRequest.put("amount", rule.getAmount());
        expenseRequest.put("categoryId", rule.getCategoryId());
        expenseRequest.put("description", "Recurring: " + rule.getName());
        expenseRequest.put("paymentMethod", "AUTO");
        expenseRequest.put("date", LocalDate.now());
        
        expenseServiceClient.createExpense(expenseRequest, String.valueOf(rule.getUserId()), userEmail);
        log.info("Created expense transaction for rule ID: {}", rule.getId());
    }

    private void updateNextDate(RecurringRule rule) {
        LocalDateTime nextDate = rule.getNextDate();
        
        switch (rule.getFrequency().toUpperCase()) {
            case "DAILY":
                nextDate = nextDate.plusDays(1);
                break;
            case "WEEKLY":
                nextDate = nextDate.plusWeeks(1);
                break;
            case "MONTHLY":
                nextDate = nextDate.plusMonths(1);
                break;
            case "YEARLY":
                nextDate = nextDate.plusYears(1);
                break;
            default:
                log.warn("Unknown frequency: {} for rule ID: {}", rule.getFrequency(), rule.getId());
                return;
        }
        
        // Check if next date exceeds end date
        if (rule.getEndDate() != null && nextDate.toLocalDate().isAfter(rule.getEndDate())) {
            log.info("Next execution date {} exceeds end date {}, deactivating rule {}", nextDate, rule.getEndDate(), rule.getId());
            rule.setActive(false);
        } else {
            rule.setNextDate(nextDate);
        }
        
        log.info("Updated next date to {} for rule ID: {}", nextDate, rule.getId());
    }
    
    private void sendNotification(Long userId, String userEmail, String ruleName, String type, String status, String errorMessage) {
        try {
            Map<String, Object> notificationRequest = new HashMap<>();
            
            if ("SUCCESS".equals(status)) {
                notificationRequest.put("title", "Recurring Executed");
                notificationRequest.put("message", String.format("Recurring '%s' (%s) executed successfully.", ruleName, type));
                notificationRequest.put("type", "INFO");
                notificationRequest.put("category", "EXPENSE".equals(type) ? "EXPENSE" : "SYSTEM");
            } else {
                notificationRequest.put("title", "Recurring Failed");
                notificationRequest.put("message", String.format("Recurring '%s' (%s) failed: %s", ruleName, type, errorMessage));
                notificationRequest.put("type", "ERROR");
                notificationRequest.put("category", "SYSTEM");
            }
            
            notificationRequest.put("isRead", false);
            
            notificationServiceClient.createNotification(String.valueOf(userId), userEmail, notificationRequest);
            log.info("Sent {} notification for recurring rule: {}", status, ruleName);
        } catch (Exception e) {
            log.error("Failed to send notification for recurring rule {}: {}", ruleName, e.getMessage(), e);
        }
    }
}

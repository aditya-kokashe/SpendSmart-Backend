package com.spendsmart.summary.service;

import com.spendsmart.summary.dto.ExpenseActivityEvent;
import com.spendsmart.summary.entity.ExpenseActivityLog;
import com.spendsmart.summary.repository.ExpenseActivityLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseActivityLogServiceImpl implements ExpenseActivityLogService {

    private final ExpenseActivityLogRepository repository;

    @Override
    public ExpenseActivityLog saveExpenseActivity(ExpenseActivityEvent event) {
        log.info("Saving expense activity event for user {}", event.getUserEmail());

        LocalDateTime eventTime = LocalDateTime.now();
        if (event.getEventTime() != null && !event.getEventTime().isBlank()) {
            try {
                eventTime = OffsetDateTime.parse(event.getEventTime()).toLocalDateTime();
            } catch (Exception e) {
                log.warn("Failed to parse eventTime {}, using now", event.getEventTime(), e);
            }
        }

        ExpenseActivityLog logEntry = ExpenseActivityLog.builder()
                .expenseId(event.getExpenseId())
                .userEmail(event.getUserEmail())
                .description(event.getDescription())
                .amount(event.getAmount())
                .categoryId(event.getCategoryId())
                .paymentMethod(event.getPaymentMethod())
                .expenseDate(event.getDate())
                .eventType(event.getEventType() == null ? "EXPENSE_CREATED" : event.getEventType())
                .eventTime(eventTime)
                .build();

        return repository.save(logEntry);
    }

    @Override
    public List<ExpenseActivityLog> getActivityLogs(String userEmail) {
        return repository.findByUserEmailOrderByEventTimeDesc(userEmail);
    }
}

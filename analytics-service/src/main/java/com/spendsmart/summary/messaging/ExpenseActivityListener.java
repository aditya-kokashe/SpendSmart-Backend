package com.spendsmart.summary.messaging;

import com.spendsmart.summary.config.RabbitMQConfig;
import com.spendsmart.summary.dto.ExpenseActivityEvent;
import com.spendsmart.summary.service.ExpenseActivityLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExpenseActivityListener {

    private final ExpenseActivityLogService activityLogService;

    @RabbitListener(queues = RabbitMQConfig.EXPENSE_ACTIVITY_QUEUE)
    public void receiveExpenseActivity(ExpenseActivityEvent event) {
        log.info("Received expense activity event for user {}", event.getUserEmail());
        activityLogService.saveExpenseActivity(event);
    }
}

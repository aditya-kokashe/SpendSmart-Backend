package com.spendsmart.summary.messaging;

import com.spendsmart.summary.config.RabbitMQConfig;
import com.spendsmart.summary.dto.ExpenseActivityEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExpenseActivityPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishExpenseActivity(ExpenseActivityEvent event) {
        if (event.getEventTime() == null || event.getEventTime().isBlank()) {
            event.setEventTime(OffsetDateTime.now().toString());
        }
        if (event.getEventType() == null || event.getEventType().isBlank()) {
            event.setEventType("EXPENSE_CREATED");
        }

        log.info("Publishing expense activity event for user {}", event.getUserEmail());
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXPENSE_ACTIVITY_EXCHANGE,
                RabbitMQConfig.EXPENSE_ACTIVITY_ROUTING_KEY,
                event
        );
    }
}

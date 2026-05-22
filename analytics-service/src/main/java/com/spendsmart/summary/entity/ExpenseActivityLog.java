package com.spendsmart.summary.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "expense_activity_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long expenseId;
    private String userEmail;
    private String description;
    private Double amount;
    private Long categoryId;
    private String paymentMethod;
    private String expenseDate;
    private String eventType;
    private LocalDateTime eventTime;
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (eventTime == null) {
            eventTime = LocalDateTime.now();
        }
    }
}

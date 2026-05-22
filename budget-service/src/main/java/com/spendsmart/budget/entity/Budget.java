package com.spendsmart.budget.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "budgets")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId; // from JWT

    private String name;

    private Double amount;

    private Double spent;

    private Long categoryId; // Foreign key to Category

    private Double alertThreshold;

    // Time-based budget period
    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(name = "is_active")
    private Boolean active;

    @Column(name = "is_eighty_percent_notified")
    private Boolean isEightyPercentNotified = false;

    @Column(name = "is_hundred_percent_notified")
    private Boolean isHundredPercentNotified = false;

    @Column(name = "is_overspent_notified")
    private Boolean isOverspentNotified = false;
}

package com.spendsmart.expense.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_balance_alerts")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserBalanceAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", unique = true, nullable = false)
    private Long userId;

    @Column(name = "is_negative_balance_notified")
    private Boolean isNegativeBalanceNotified = false;

    @Column(name = "last_balance")
    private Double lastBalance;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

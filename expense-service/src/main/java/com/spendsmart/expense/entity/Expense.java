package com.spendsmart.expense.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId; // Foreign key to User

    private Double amount;

    private Long categoryId; // Foreign key to Category

    private String description;

    private String paymentMethod; // CASH, CARD, UPI, BANK, WALLET

    private LocalDate date;
}

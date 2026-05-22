package com.spendsmart.income.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Income {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId; // from JWT

    private Double amount;

    private Long categoryId; // Foreign key to Category

    private String source; // SALARY, FREELANCE, BUSINESS, INVESTMENT, GIFT, OTHER

    private String description;

    private Boolean isRecurring;

    private LocalDate date;
}

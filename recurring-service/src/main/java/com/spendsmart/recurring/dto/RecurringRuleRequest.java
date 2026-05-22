package com.spendsmart.recurring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecurringRuleRequest {

    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Type is required")
    @Pattern(regexp = "^(EXPENSE|INCOME|PAYMENT)$", message = "Type must be one of: EXPENSE, INCOME, PAYMENT")
    private String type; // EXPENSE, INCOME, PAYMENT

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private Double amount;

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    @NotBlank(message = "Frequency is required")
    @Pattern(regexp = "^(DAILY|WEEKLY|MONTHLY|YEARLY)$", message = "Frequency must be one of: DAILY, WEEKLY, MONTHLY, YEARLY")
    private String frequency; // DAILY, WEEKLY, MONTHLY, YEARLY

    private LocalDate startDate;

    private LocalDate endDate; // Optional: when rule should stop
}

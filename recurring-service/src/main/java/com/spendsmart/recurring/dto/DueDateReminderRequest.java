package com.spendsmart.recurring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DueDateReminderRequest {

    @NotBlank(message = "Reminder title is required")
    @Size(min = 2, max = 100, message = "Title must be between 2 and 100 characters")
    private String title;

    @NotBlank(message = "Reminder message is required")
    @Size(min = 5, max = 500, message = "Message must be between 5 and 500 characters")
    private String message;

    @NotBlank(message = "Target type is required")
    @Pattern(regexp = "^(BUDGET|EXPENSE|PAYMENT|BILL)$", message = "Target type must be one of: BUDGET, EXPENSE, PAYMENT, BILL")
    private String targetType; // BUDGET, EXPENSE, PAYMENT, BILL

    private Long targetId; // ID of the target entity

    @NotNull(message = "Due date is required")
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Due date must be in YYYY-MM-DD format")
    private String dueDate;

    @NotNull(message = "Reminder date is required")
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Reminder date must be in YYYY-MM-DD format")
    private String reminderDate;

    @NotNull(message = "Reminder time is required")
    @Pattern(regexp = "^([01]?[0-9]|2[0-3]):[0-5][0-9]$", message = "Reminder time must be in HH:MM format")
    private String reminderTime;

    @Pattern(regexp = "^(EMAIL|SMS|PUSH|IN_APP)$", message = "Reminder type must be one of: EMAIL, SMS, PUSH, IN_APP")
    private String reminderType; // EMAIL, SMS, PUSH, IN_APP

    private Integer reminderDaysBefore; // Days before due date to send reminder

    private Boolean isRecurring; // Whether this is a recurring reminder

    @Pattern(regexp = "^(DAILY|WEEKLY|MONTHLY)$", message = "Frequency must be one of: DAILY, WEEKLY, MONTHLY")
    private String frequency; // DAILY, WEEKLY, MONTHLY

    private Boolean isActive;

    @Size(max = 1000, message = "Metadata cannot exceed 1000 characters")
    private String metadata; // JSON string for additional data
}

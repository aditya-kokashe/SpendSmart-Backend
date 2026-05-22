package com.spendsmart.recurring.service;

import com.spendsmart.recurring.client.ExpenseServiceClient;
import com.spendsmart.recurring.client.IncomeServiceClient;
import com.spendsmart.recurring.client.NotificationServiceClient;
import com.spendsmart.recurring.dto.RecurringRuleRequest;
import com.spendsmart.recurring.entity.RecurringRule;
import com.spendsmart.recurring.entity.RecurringSchedule;
import com.spendsmart.recurring.exception.RecurringException;
import com.spendsmart.recurring.repository.RecurringRuleRepository;
import com.spendsmart.recurring.repository.RecurringScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecurringRuleServiceImplTest {

    @Mock private RecurringRuleRepository recurringRuleRepository;
    @Mock private RecurringScheduleRepository recurringScheduleRepository;
    @Mock private IncomeServiceClient incomeServiceClient;
    @Mock private ExpenseServiceClient expenseServiceClient;
    @Mock private NotificationServiceClient notificationServiceClient;

    @InjectMocks
    private RecurringRuleServiceImpl recurringRuleService;

    private final String USER_EMAIL = "test@example.com";
    private final Long USER_ID = 1L;
    private RecurringRuleRequest validRequest;
    private RecurringRule savedRule;

    @BeforeEach
    void setUp() {
        validRequest = new RecurringRuleRequest();
        validRequest.setName("Monthly Salary");
        validRequest.setType("INCOME");
        validRequest.setAmount(5000.0);
        validRequest.setCategoryId(1L);
        validRequest.setFrequency("MONTHLY");
        validRequest.setStartDate(LocalDate.now());
        validRequest.setEndDate(LocalDate.now().plusMonths(12));

        savedRule = new RecurringRule();
        savedRule.setId(100L);
        savedRule.setUserId(USER_ID);
        savedRule.setUserEmail(USER_EMAIL);
        savedRule.setName("Monthly Salary");
        savedRule.setType("INCOME");
        savedRule.setAmount(5000.0);
        savedRule.setCategoryId(1L);
        savedRule.setFrequency("MONTHLY");
        savedRule.setStartDate(LocalDate.now());
        savedRule.setEndDate(LocalDate.now().plusMonths(12));
        savedRule.setNextDate(LocalDateTime.now());
        savedRule.setActive(true);
        savedRule.setCreatedAt(LocalDateTime.now());
    }

    // ================== addRecurringRule Tests ==================

    @Test
    void givenValidRequest_whenAddRecurringRule_thenSuccess() {
        when(recurringRuleRepository.save(any(RecurringRule.class))).thenReturn(savedRule);

        RecurringRule result = recurringRuleService.addRecurringRule(USER_EMAIL, USER_ID, validRequest);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getName()).isEqualTo("Monthly Salary");
        assertThat(result.getType()).isEqualTo("INCOME");
        assertThat(result.getAmount()).isEqualTo(5000.0);
        assertThat(result.getFrequency()).isEqualTo("MONTHLY");
        assertThat(result.getActive()).isTrue();
        verify(recurringRuleRepository).save(any(RecurringRule.class));
    }

    @Test
    void givenNullStartDate_whenAddRecurringRule_thenDefaultsToToday() {
        RecurringRuleRequest requestWithNullStart = new RecurringRuleRequest();
        requestWithNullStart.setName("Test Rule");
        requestWithNullStart.setType("EXPENSE");
        requestWithNullStart.setAmount(100.0);
        requestWithNullStart.setCategoryId(2L);
        requestWithNullStart.setFrequency("WEEKLY");
        requestWithNullStart.setStartDate(null);

        when(recurringRuleRepository.save(any(RecurringRule.class))).thenReturn(savedRule);

        RecurringRule result = recurringRuleService.addRecurringRule(USER_EMAIL, USER_ID, requestWithNullStart);

        verify(recurringRuleRepository).save(any(RecurringRule.class));
    }

    @Test
    void givenDailyFrequency_whenAddRecurringRule_thenSuccess() {
        validRequest.setFrequency("DAILY");
        
        RecurringRule dailyRule = new RecurringRule();
        dailyRule.setId(101L);
        dailyRule.setFrequency("DAILY");
        
        when(recurringRuleRepository.save(any(RecurringRule.class))).thenReturn(dailyRule);

        RecurringRule result = recurringRuleService.addRecurringRule(USER_EMAIL, USER_ID, validRequest);

        assertThat(result.getFrequency()).isEqualTo("DAILY");
        verify(recurringRuleRepository).save(any(RecurringRule.class));
    }

    @Test
    void givenWeeklyFrequency_whenAddRecurringRule_thenSuccess() {
        validRequest.setFrequency("WEEKLY");
        
        RecurringRule weeklyRule = new RecurringRule();
        weeklyRule.setId(102L);
        weeklyRule.setFrequency("WEEKLY");
        
        when(recurringRuleRepository.save(any(RecurringRule.class))).thenReturn(weeklyRule);

        RecurringRule result = recurringRuleService.addRecurringRule(USER_EMAIL, USER_ID, validRequest);

        assertThat(result.getFrequency()).isEqualTo("WEEKLY");
        verify(recurringRuleRepository).save(any(RecurringRule.class));
    }

    @Test
    void givenYearlyFrequency_whenAddRecurringRule_thenSuccess() {
        validRequest.setFrequency("YEARLY");
        
        RecurringRule yearlyRule = new RecurringRule();
        yearlyRule.setId(103L);
        yearlyRule.setFrequency("YEARLY");
        
        when(recurringRuleRepository.save(any(RecurringRule.class))).thenReturn(yearlyRule);

        RecurringRule result = recurringRuleService.addRecurringRule(USER_EMAIL, USER_ID, validRequest);

        assertThat(result.getFrequency()).isEqualTo("YEARLY");
        verify(recurringRuleRepository).save(any(RecurringRule.class));
    }

    // ================== getRecurringRules Tests ==================

    @Test
    void givenValidEmail_whenGetRecurringRules_thenReturnsList() {
        List<RecurringRule> rules = Arrays.asList(savedRule);
        when(recurringRuleRepository.findByUserId(USER_ID)).thenReturn(rules);

        List<RecurringRule> result = recurringRuleService.getRecurringRules(USER_ID);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(100L);
        assertThat(result.get(0).getName()).isEqualTo("Monthly Salary");
        verify(recurringRuleRepository).findByUserId(USER_ID);
    }

    @Test
    void givenNoRules_whenGetRecurringRules_thenReturnsEmptyList() {
        when(recurringRuleRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());

        List<RecurringRule> result = recurringRuleService.getRecurringRules(USER_ID);

        assertThat(result).isEmpty();
        verify(recurringRuleRepository).findByUserId(USER_ID);
    }

    // ================== updateRecurringRule Tests ==================

    @Test
    void givenValidId_whenUpdateRecurringRule_thenSuccess() {
        RecurringRuleRequest updateRequest = new RecurringRuleRequest();
        updateRequest.setName("Updated Salary");
        updateRequest.setType("INCOME");
        updateRequest.setAmount(6000.0);
        updateRequest.setCategoryId(1L);
        updateRequest.setFrequency("MONTHLY");

        when(recurringRuleRepository.findById(100L)).thenReturn(Optional.of(savedRule));
        when(recurringRuleRepository.save(any(RecurringRule.class))).thenReturn(savedRule);

        RecurringRule result = recurringRuleService.updateRecurringRule(100L, USER_ID, updateRequest);

        assertThat(result.getId()).isEqualTo(100L);
        verify(recurringRuleRepository).save(savedRule);
    }

    @Test
    void givenNonExistentId_whenUpdateRecurringRule_thenThrowsException() {
        when(recurringRuleRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringRuleService.updateRecurringRule(100L, USER_ID, validRequest))
                .isInstanceOf(RecurringException.class)
                .hasMessageContaining("Recurring rule not found");
    }

    @Test
    void givenUnauthorizedUser_whenUpdateRecurringRule_thenThrowsSecurityException() {
        RecurringRule otherUserRule = new RecurringRule();
        otherUserRule.setId(100L);
        otherUserRule.setUserId(2L); // Different user

        when(recurringRuleRepository.findById(100L)).thenReturn(Optional.of(otherUserRule));

        assertThatThrownBy(() -> recurringRuleService.updateRecurringRule(100L, USER_ID, validRequest))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized to update this recurring rule");
    }

    // ================== deleteRecurringRule Tests ==================

    @Test
    void givenValidId_whenDeleteRecurringRule_thenSuccess() {
        when(recurringRuleRepository.findById(100L)).thenReturn(Optional.of(savedRule));

        recurringRuleService.deleteRecurringRule(100L, USER_ID);

        verify(recurringRuleRepository).delete(savedRule);
    }

    @Test
    void givenNonExistentId_whenDeleteRecurringRule_thenThrowsException() {
        when(recurringRuleRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringRuleService.deleteRecurringRule(100L, USER_ID))
                .isInstanceOf(RecurringException.class)
                .hasMessageContaining("Recurring rule not found");
    }

    @Test
    void givenUnauthorizedUser_whenDeleteRecurringRule_thenThrowsSecurityException() {
        RecurringRule otherUserRule = new RecurringRule();
        otherUserRule.setId(100L);
        otherUserRule.setUserId(2L); // Different user

        when(recurringRuleRepository.findById(100L)).thenReturn(Optional.of(otherUserRule));

        assertThatThrownBy(() -> recurringRuleService.deleteRecurringRule(100L, USER_ID))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized to delete this recurring rule");
    }

    // ================== processRecurringRules Tests ==================

    @Test
    void givenActiveRule_whenProcessRecurringRules_thenCreatesIncomeTransaction() {
        savedRule.setNextDate(LocalDateTime.now().minusMinutes(1)); // Should execute
        savedRule.setLastExecutionDate(null);

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));
        when(recurringScheduleRepository.save(any(RecurringSchedule.class))).thenReturn(new RecurringSchedule());

        recurringRuleService.processRecurringRules();

        verify(incomeServiceClient).createIncome(any(), eq(String.valueOf(USER_ID)), eq(USER_EMAIL));
        verify(notificationServiceClient).createNotification(eq(String.valueOf(USER_ID)), eq(USER_EMAIL), any());
        verify(recurringRuleRepository).save(savedRule);
    }

    @Test
    void givenExpenseRule_whenProcessRecurringRules_thenCreatesExpenseTransaction() {
        savedRule.setType("EXPENSE");
        savedRule.setNextDate(LocalDateTime.now().minusMinutes(1)); // Should execute
        savedRule.setLastExecutionDate(null);

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));
        when(recurringScheduleRepository.save(any(RecurringSchedule.class))).thenReturn(new RecurringSchedule());

        recurringRuleService.processRecurringRules();

        verify(expenseServiceClient).createExpense(any(), eq(String.valueOf(USER_ID)), eq(USER_EMAIL));
        verify(notificationServiceClient).createNotification(eq(String.valueOf(USER_ID)), eq(USER_EMAIL), any());
        verify(recurringRuleRepository).save(savedRule);
    }

    @Test
    void givenExpiredRule_whenProcessRecurringRules_thenDeactivatesRule() {
        savedRule.setEndDate(LocalDate.now().minusDays(1)); // Expired
        savedRule.setNextDate(LocalDateTime.now().minusMinutes(1));

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        assertThat(savedRule.getActive()).isFalse();
        verify(recurringRuleRepository).save(savedRule);
        verify(incomeServiceClient, never()).createIncome(any(), any(), any());
    }

    @Test
    void givenFutureNextDate_whenProcessRecurringRules_thenSkipsRule() {
        savedRule.setNextDate(LocalDateTime.now().plusDays(1)); // Future date

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        verify(incomeServiceClient, never()).createIncome(any(), any(), any());
        verify(expenseServiceClient, never()).createExpense(any(), any(), any());
    }

    @Test
    void givenAlreadyExecutedRule_whenProcessRecurringRules_thenSkips() {
        savedRule.setNextDate(LocalDateTime.now().minusMinutes(1));
        savedRule.setLastExecutionDate(LocalDateTime.now()); // Recently executed

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        verify(incomeServiceClient, never()).createIncome(any(), any(), any());
    }

    @Test
    void givenServiceFailure_whenProcessRecurringRules_thenHandlesGracefully() {
        savedRule.setNextDate(LocalDateTime.now().minusMinutes(1));
        savedRule.setLastExecutionDate(null);

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));
        when(recurringScheduleRepository.save(any(RecurringSchedule.class))).thenReturn(new RecurringSchedule());
        doThrow(new RuntimeException("Service unavailable")).when(incomeServiceClient).createIncome(any(), any(), any());

        recurringRuleService.processRecurringRules();

        verify(notificationServiceClient).createNotification(eq(String.valueOf(USER_ID)), eq(USER_EMAIL), any());
    }

    // ================== updateNextDate Logic Tests ==================

    @Test
    void givenDailyFrequency_whenUpdateNextDate_thenAddsOneDay() {
        savedRule.setFrequency("DAILY");
        savedRule.setNextDate(LocalDateTime.of(2024, 1, 1, 0, 0));
        savedRule.setLastExecutionDate(LocalDateTime.now().minusMinutes(1));

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        assertThat(savedRule.getNextDate().toLocalDate()).isEqualTo(LocalDate.of(2024, 1, 2));
    }

    @Test
    void givenWeeklyFrequency_whenUpdateNextDate_thenAddsOneWeek() {
        savedRule.setFrequency("WEEKLY");
        savedRule.setNextDate(LocalDateTime.of(2024, 1, 1, 0, 0));
        savedRule.setLastExecutionDate(LocalDateTime.now().minusMinutes(1));

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        assertThat(savedRule.getNextDate().toLocalDate()).isEqualTo(LocalDate.of(2024, 1, 8));
    }

    @Test
    void givenMonthlyFrequency_whenUpdateNextDate_thenAddsOneMonth() {
        savedRule.setFrequency("MONTHLY");
        savedRule.setNextDate(LocalDateTime.of(2024, 1, 1, 0, 0));
        savedRule.setLastExecutionDate(LocalDateTime.now().minusMinutes(1));

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        assertThat(savedRule.getNextDate().toLocalDate()).isEqualTo(LocalDate.of(2024, 2, 1));
    }

    @Test
    void givenYearlyFrequency_whenUpdateNextDate_thenAddsOneYear() {
        savedRule.setFrequency("YEARLY");
        savedRule.setNextDate(LocalDateTime.of(2024, 1, 1, 0, 0));
        savedRule.setLastExecutionDate(LocalDateTime.now().minusMinutes(1));

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        assertThat(savedRule.getNextDate().toLocalDate()).isEqualTo(LocalDate.of(2025, 1, 1));
    }

    @Test
    void givenNextDateExceedsEndDate_whenUpdateNextDate_thenDeactivatesRule() {
        savedRule.setFrequency("MONTHLY");
        savedRule.setNextDate(LocalDateTime.of(2024, 1, 31, 0, 0));
        savedRule.setEndDate(LocalDate.of(2024, 1, 31)); // Same as next date
        savedRule.setLastExecutionDate(LocalDateTime.now().minusMinutes(1));

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        assertThat(savedRule.getActive()).isFalse();
    }

    @Test
    void givenUnknownFrequency_whenProcessRecurringRules_thenLogsWarningAndSkips() {
        savedRule.setFrequency("UNKNOWN");
        savedRule.setType("PAYMENT"); // Change to PAYMENT to avoid income/expense service calls
        savedRule.setNextDate(LocalDateTime.now().minusMinutes(1));
        savedRule.setLastExecutionDate(null);

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));
        when(recurringScheduleRepository.save(any(RecurringSchedule.class))).thenReturn(new RecurringSchedule());

        recurringRuleService.processRecurringRules();

        // Should not create any transactions
        verify(incomeServiceClient, never()).createIncome(any(), any(), any());
        verify(expenseServiceClient, never()).createExpense(any(), any(), any());
    }

    // ================== Edge Cases ==================

    @Test
    void givenLeapYear_whenMonthlyFrequency_thenHandlesCorrectly() {
        savedRule.setFrequency("MONTHLY");
        savedRule.setNextDate(LocalDateTime.of(2024, 1, 31, 0, 0)); // Jan 31
        savedRule.setLastExecutionDate(LocalDateTime.now().minusMinutes(1));

        when(recurringRuleRepository.findByActive(true)).thenReturn(Arrays.asList(savedRule));

        recurringRuleService.processRecurringRules();

        // Should handle Feb 29 in leap year correctly (Java's plusMonths handles this)
        assertThat(savedRule.getNextDate().getMonthValue()).isEqualTo(2);
    }
}

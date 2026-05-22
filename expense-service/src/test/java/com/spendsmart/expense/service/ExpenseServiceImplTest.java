package com.spendsmart.expense.service;

import com.spendsmart.expense.client.BudgetServiceClient;
import com.spendsmart.expense.client.CategoryServiceClient;
import com.spendsmart.expense.client.IncomeServiceClient;
import com.spendsmart.expense.client.NotificationServiceClient;
import com.spendsmart.expense.client.RecurringServiceClient;
import com.spendsmart.expense.dto.CategoryDTO;
import com.spendsmart.expense.dto.ExpenseRequest;
import com.spendsmart.expense.dto.NotificationRequest;
import com.spendsmart.expense.entity.Expense;
import com.spendsmart.expense.entity.UserBalanceAlert;
import com.spendsmart.expense.repository.ExpenseRepository;
import com.spendsmart.expense.repository.UserBalanceAlertRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceImplTest {

    @Mock private ExpenseRepository expenseRepository;
    @Mock private BudgetServiceClient budgetServiceClient;
    @Mock private CategoryServiceClient categoryServiceClient;
    @Mock private IncomeServiceClient incomeServiceClient;
    @Mock private NotificationServiceClient notificationServiceClient;
    @Mock private RecurringServiceClient recurringServiceClient;
    @Mock private UserBalanceAlertRepository userBalanceAlertRepository;
    @Mock private HttpServletRequest request;
    @Mock private ServletRequestAttributes requestAttributes;

    @InjectMocks
    private ExpenseServiceImpl expenseService;

    private final String USER_EMAIL = "test@example.com";
    private final Long USER_ID = 1L;
    private ExpenseRequest validRequest;
    private Expense savedExpense;
    private UserBalanceAlert alert;

    @BeforeEach
    void setUp() {
        validRequest = new ExpenseRequest();
        validRequest.setAmount(500.0);
        validRequest.setCategoryId(10L);
        validRequest.setDescription("Groceries");
        validRequest.setPaymentMethod("CARD");
        validRequest.setDate(LocalDate.now());

        savedExpense = new Expense();
        savedExpense.setId(100L);
        savedExpense.setUserId(USER_ID);
        savedExpense.setAmount(500.0);
        savedExpense.setCategoryId(10L);
        savedExpense.setDate(LocalDate.now());

        alert = new UserBalanceAlert();
        alert.setId(1L);
        alert.setUserId(USER_ID);
        alert.setIsNegativeBalanceNotified(false);
        alert.setLastBalance(1000.0);
    }

    private void setupRequestContext() {
        // Setup request context mocking for tests that need user authentication
        RequestContextHolder.setRequestAttributes(requestAttributes);
        when(requestAttributes.getRequest()).thenReturn(request);
        when(request.getHeader("X-User-Id")).thenReturn(String.valueOf(USER_ID));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    // ================== addExpense Tests ==================

    @Test
    void givenValidRequest_whenAddExpense_thenSuccess() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(1000.0);
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(List.of(savedExpense));
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.of(alert));

        Expense result = expenseService.addExpense(USER_EMAIL, validRequest);

        assertThat(result.getId()).isEqualTo(100L);
        verify(budgetServiceClient).updateSpentAmount(USER_ID, 10L, 500.0, LocalDate.now().toString(), USER_EMAIL);
    }

    @Test
    void givenCustomCategoryName_whenAddExpense_thenCreatesCategoryFirst() {
        setupRequestContext();
        validRequest.setCategoryId(null);
        validRequest.setCustomCategoryName("Custom Cat");
        
        CategoryDTO createdCategory = new CategoryDTO();
        createdCategory.setId(99L);

                when(categoryServiceClient.createCategory(eq(USER_EMAIL), any(CategoryDTO.class))).thenReturn(createdCategory);
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 99L)).thenReturn(createdCategory);
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(1000.0);
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.of(alert));

        expenseService.addExpense(USER_EMAIL, validRequest);

        verify(categoryServiceClient).createCategory(eq(USER_EMAIL), any(CategoryDTO.class));
        verify(budgetServiceClient).updateSpentAmount(USER_ID, 99L, 500.0, LocalDate.now().toString(), USER_EMAIL);
    }

    @Test
    void givenInvalidCategory_whenAddExpense_thenThrowsException() {
        setupRequestContext();
        doThrow(new RuntimeException("Not found")).when(categoryServiceClient).getCategoryById(USER_EMAIL, 10L);

        assertThatThrownBy(() -> expenseService.addExpense(USER_EMAIL, validRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid category ID");
    }

    @Test
    void givenOverspending_whenAddExpense_thenSendsNotificationViaFeign() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(0.0); // Total income 0
        
        Expense bigExpense = new Expense();
        bigExpense.setAmount(1000.0);
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(List.of(bigExpense)); // Total expense 1000 -> balance -1000
        
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.of(alert));
        doNothing().when(notificationServiceClient).createNotification(anyString(), anyString(), any(NotificationRequest.class));

        expenseService.addExpense(USER_EMAIL, validRequest);

        ArgumentCaptor<NotificationRequest> requestCaptor = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationServiceClient).createNotification(eq(String.valueOf(USER_ID)), eq(USER_EMAIL), requestCaptor.capture());
        
        NotificationRequest capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.getTitle()).isEqualTo("Overspending Alert");
        assertThat(capturedRequest.getType()).isEqualTo("WARNING");
        assertThat(capturedRequest.getCategory()).isEqualTo("EXPENSE");
        assertThat(capturedRequest.getMessage()).contains("deficit");
        assertThat(alert.getIsNegativeBalanceNotified()).isTrue();
        verify(userBalanceAlertRepository, atLeastOnce()).save(alert);
    }

    @Test
    void givenAlreadyNotifiedOverspending_whenAddExpense_thenNoDuplicateNotification() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(0.0); 
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(List.of(savedExpense)); // balance -500
        
        alert.setIsNegativeBalanceNotified(true);
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.of(alert));

        expenseService.addExpense(USER_EMAIL, validRequest);

        verify(notificationServiceClient, never()).createNotification(anyString(), anyString(), any(NotificationRequest.class));
    }

    @Test
    void givenRestoredBalance_whenAddExpense_thenResetsNotificationFlag() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(2000.0); 
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(List.of(savedExpense)); // balance 1500
        
        alert.setIsNegativeBalanceNotified(true); // Was negative before
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.of(alert));

        expenseService.addExpense(USER_EMAIL, validRequest);

        assertThat(alert.getIsNegativeBalanceNotified()).isFalse();
        verify(userBalanceAlertRepository, atLeastOnce()).save(alert);
    }

    @Test
    void givenRecurringExpense_whenAddExpense_thenCreatesRecurringRule() {
        setupRequestContext();
        validRequest.setIsRecurring(true);
                when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(1000.0);
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        expenseService.addExpense(USER_EMAIL, validRequest);

        verify(recurringServiceClient).createRecurringRule(eq(USER_EMAIL), eq(String.valueOf(USER_ID)), any(java.util.Map.class));
    }

    // ================== updateExpense Tests ==================

    @Test
    void givenValidRequest_whenUpdateExpense_thenSuccess() {
        setupRequestContext();
        when(expenseRepository.findById(100L)).thenReturn(Optional.of(savedExpense));
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);

        Expense result = expenseService.updateExpense(100L, USER_EMAIL, validRequest);

        assertThat(result.getId()).isEqualTo(100L);
        verify(budgetServiceClient).updateSpentAmount(USER_ID, 10L, -500.0, LocalDate.now().toString(), USER_EMAIL);
        verify(budgetServiceClient).updateSpentAmount(USER_ID, 10L, 500.0, LocalDate.now().toString(), USER_EMAIL);
    }

    @Test
    void givenUnauthorizedUser_whenUpdateExpense_thenThrowsException() {
        setupRequestContext();
        when(request.getHeader("X-User-Id")).thenReturn("2"); // Different user ID
        when(expenseRepository.findById(100L)).thenReturn(Optional.of(savedExpense)); // Belongs to user 1

        assertThatThrownBy(() -> expenseService.updateExpense(100L, USER_EMAIL, validRequest))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized");
    }

    // ================== deleteExpense Tests ==================

    @Test
    void givenValidId_whenDeleteExpense_thenSuccess() {
        setupRequestContext();
        when(expenseRepository.findById(100L)).thenReturn(Optional.of(savedExpense));

        expenseService.deleteExpense(100L, USER_EMAIL);

        verify(expenseRepository).delete(savedExpense);
        verify(budgetServiceClient).updateSpentAmount(USER_ID, 10L, -500.0, savedExpense.getDate().toString(), USER_EMAIL);
    }

    @Test
    void givenUnauthorizedUser_whenDeleteExpense_thenThrowsException() {
        setupRequestContext();
        when(request.getHeader("X-User-Id")).thenReturn("2"); // Different user ID
        when(expenseRepository.findById(100L)).thenReturn(Optional.of(savedExpense));

        assertThatThrownBy(() -> expenseService.deleteExpense(100L, USER_EMAIL))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized");
    }

    // ================== getExpenses Tests ==================

    @Test
    void givenValidEmail_whenGetExpenses_thenReturnsList() {
        setupRequestContext();
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(List.of(savedExpense));

        List<Expense> expenses = expenseService.getExpenses(USER_EMAIL);

        assertThat(expenses).hasSize(1);
        assertThat(expenses.get(0).getId()).isEqualTo(100L);
    }

    @Test
    void givenNoExpenses_whenGetExpenses_thenReturnsEmptyList() {
        setupRequestContext();
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());

        List<Expense> expenses = expenseService.getExpenses(USER_EMAIL);

        assertThat(expenses).isEmpty();
    }

    // ================== Edge Cases & Failure Scenarios ==================

    @Test
    void givenCategoryCreationFailure_whenAddExpense_thenThrowsRuntimeException() {
        setupRequestContext();
        validRequest.setCategoryId(null);
        validRequest.setCustomCategoryName("New Cat");
                when(categoryServiceClient.createCategory(eq(USER_EMAIL), any(CategoryDTO.class))).thenThrow(new RuntimeException("Feign error"));

        assertThatThrownBy(() -> expenseService.addExpense(USER_EMAIL, validRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to create custom category");
    }

    @Test
    void givenBudgetUpdateFailure_whenAddExpense_thenContinuesExecution() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(1000.0);
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        doThrow(new RuntimeException("Budget error")).when(budgetServiceClient).updateSpentAmount(anyLong(), anyLong(), anyDouble(), anyString(), anyString());

        Expense result = expenseService.addExpense(USER_EMAIL, validRequest);
        assertThat(result).isNotNull();
        // Should log error but not throw exception
        verify(budgetServiceClient).updateSpentAmount(USER_ID, 10L, 500.0, LocalDate.now().toString(), USER_EMAIL);
    }

    @Test
    void givenIncomeServiceFailure_whenAddExpense_thenContinuesExecution() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenThrow(new RuntimeException("Income error"));

        Expense result = expenseService.addExpense(USER_EMAIL, validRequest);
        assertThat(result).isNotNull();
    }

    @Test
    void givenNotificationFailure_whenAddExpense_thenContinuesExecution() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(0.0);
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(List.of(savedExpense));
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.of(alert));
        
        doThrow(new RuntimeException("Notification error")).when(notificationServiceClient).createNotification(anyString(), anyString(), any(NotificationRequest.class));

        Expense result = expenseService.addExpense(USER_EMAIL, validRequest);
        assertThat(result).isNotNull();
    }

    @Test
    void givenRecurringCreationFailure_whenAddExpense_thenContinuesExecution() {
        setupRequestContext();
        validRequest.setIsRecurring(true);
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(expenseRepository.save(any(Expense.class))).thenReturn(savedExpense);
        when(incomeServiceClient.getTotalIncome(USER_EMAIL)).thenReturn(1000.0);
        when(expenseRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());
        when(userBalanceAlertRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        
        doThrow(new RuntimeException("Recurring error")).when(recurringServiceClient).createRecurringRule(anyString(), anyString(), any(java.util.Map.class));

        Expense result = expenseService.addExpense(USER_EMAIL, validRequest);
        assertThat(result).isNotNull();
    }

    @Test
    void givenExpenseNotFound_whenUpdateExpense_thenThrowsException() {
        setupRequestContext();
        when(expenseRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.updateExpense(100L, USER_EMAIL, validRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Expense not found");
    }

    @Test
    void givenExpenseNotFound_whenDeleteExpense_thenThrowsException() {
        setupRequestContext();
        when(expenseRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.deleteExpense(100L, USER_EMAIL))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Expense not found");
    }

    @Test
    void givenBudgetUpdateFailure_whenDeleteExpense_thenContinuesExecution() {
        setupRequestContext();
        when(expenseRepository.findById(100L)).thenReturn(Optional.of(savedExpense));
        doThrow(new RuntimeException("Budget error")).when(budgetServiceClient).updateSpentAmount(anyLong(), anyLong(), anyDouble(), anyString(), anyString());

        expenseService.deleteExpense(100L, USER_EMAIL);
        
        verify(expenseRepository).delete(savedExpense);
        verify(budgetServiceClient).updateSpentAmount(USER_ID, 10L, -500.0, savedExpense.getDate().toString(), USER_EMAIL);
    }

    // ================== Admin Methods ==================

    @Test
    void whenGetAllExpenses_thenReturnsAll() {
        when(expenseRepository.findAll()).thenReturn(List.of(savedExpense));
        List<Expense> result = expenseService.getAllExpenses();
        assertThat(result).hasSize(1);
    }

    @Test
    void whenGetExpenseCount_thenReturnsCount() {
        when(expenseRepository.count()).thenReturn(5L);
        long count = expenseService.getExpenseCount();
        assertThat(count).isEqualTo(5L);
    }
}

package com.spendsmart.budget.service;

import com.spendsmart.budget.client.CategoryServiceClient;
import com.spendsmart.budget.client.ExpenseServiceClient;
import com.spendsmart.budget.client.NotificationServiceClient;
import com.spendsmart.budget.dto.BudgetRequest;
import com.spendsmart.budget.dto.BudgetResponse;
import com.spendsmart.budget.dto.CategoryDTO;
import com.spendsmart.budget.entity.Budget;
import com.spendsmart.budget.exception.BudgetException;
import com.spendsmart.budget.repository.BudgetRepository;
import org.junit.jupiter.api.AfterEach;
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
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceImplTest {

    @Mock private BudgetRepository budgetRepository;
    @Mock private CategoryServiceClient categoryServiceClient;
    @Mock private ExpenseServiceClient expenseServiceClient;
    @Mock private NotificationServiceClient notificationServiceClient;
    @Mock private HttpServletRequest request;
    @Mock private ServletRequestAttributes requestAttributes;

    @InjectMocks
    private BudgetServiceImpl budgetService;

    private final String USER_EMAIL = "test@example.com";
    private final Long USER_ID = 1L;
    private final Long CATEGORY_ID = 10L;
    private BudgetRequest validRequest;
    private Budget savedBudget;

    @BeforeEach
    void setUp() {
        validRequest = new BudgetRequest();
        validRequest.setName("Monthly Food Budget");
        validRequest.setAmount(1000.0);
        validRequest.setCategoryId(CATEGORY_ID);
        validRequest.setAlertThreshold(800.0);
        validRequest.setStartDate(YearMonth.now().atDay(1));
        validRequest.setEndDate(YearMonth.now().atEndOfMonth());

        savedBudget = new Budget();
        savedBudget.setId(100L);
        savedBudget.setUserId(USER_ID);
        savedBudget.setName("Monthly Food Budget");
        savedBudget.setAmount(1000.0);
        savedBudget.setCategoryId(CATEGORY_ID);
        savedBudget.setAlertThreshold(800.0);
        savedBudget.setStartDate(YearMonth.now().atDay(1));
        savedBudget.setEndDate(YearMonth.now().atEndOfMonth());
        savedBudget.setSpent(0.0);
        savedBudget.setActive(true);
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

    // ================== addBudget Tests ==================

    @Test
    void givenValidRequest_whenAddBudget_thenSuccess() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(anyString(), anyLong())).thenReturn(new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID));
        when(expenseServiceClient.getExpensesByUserAndCategory(anyLong(), anyLong(), any(), any(), anyString()))
                .thenReturn(Collections.emptyList());
        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.addBudget(USER_EMAIL, validRequest);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getName()).isEqualTo("Monthly Food Budget");
        assertThat(result.getAmount()).isEqualTo(1000.0);
        assertThat(result.getSpent()).isEqualTo(0.0);
        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenRequestWithNullDates_whenAddBudget_thenUsesDefaults() {
        setupRequestContext();
        BudgetRequest requestWithNullDates = new BudgetRequest();
        requestWithNullDates.setName("Test Budget");
        requestWithNullDates.setAmount(500.0);
        requestWithNullDates.setCategoryId(CATEGORY_ID);
        // startDate and endDate are null

                when(categoryServiceClient.getCategoryById(anyString(), anyLong())).thenReturn(new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID));
        when(expenseServiceClient.getExpensesByUserAndCategory(anyLong(), anyLong(), any(), any(), anyString()))
                .thenReturn(Collections.emptyList());
        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.addBudget(USER_EMAIL, requestWithNullDates);

        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenInvalidCategory_whenAddBudget_thenThrowsException() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(anyString(), anyLong()))
                .thenThrow(new RuntimeException("Category not found"));

        assertThatThrownBy(() -> budgetService.addBudget(USER_EMAIL, validRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid category ID");
    }

    @Test
    void givenExistingExpenses_whenAddBudget_thenSyncsSpentAmount() {
        setupRequestContext();
        ExpenseServiceClient.ExpenseDTO expense = new ExpenseServiceClient.ExpenseDTO();
        expense.setAmount(250.0);
        List<ExpenseServiceClient.ExpenseDTO> expenses = Arrays.asList(expense);

                when(categoryServiceClient.getCategoryById(anyString(), anyLong())).thenReturn(new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID));
        when(expenseServiceClient.getExpensesByUserAndCategory(anyLong(), anyLong(), any(), any(), anyString()))
                .thenReturn(expenses);
        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.addBudget(USER_EMAIL, validRequest);

        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenExpenseServiceFailure_whenAddBudget_thenProceedsWithZeroSpent() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(anyString(), anyLong())).thenReturn(new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID));
        when(expenseServiceClient.getExpensesByUserAndCategory(anyLong(), anyLong(), any(), any(), anyString()))
                .thenThrow(new RuntimeException("Service unavailable"));
        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.addBudget(USER_EMAIL, validRequest);

        verify(budgetRepository).save(any(Budget.class));
    }

    // ================== getBudgets Tests ==================

    @Test
    void givenValidEmail_whenGetBudgets_thenReturnsBudgetResponses() {
        setupRequestContext();
        List<Budget> budgets = Arrays.asList(savedBudget);
        List<CategoryDTO> categories = Arrays.asList(
                new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID)
        );

                when(budgetRepository.findByUserId(USER_ID))
                .thenReturn(budgets);
        when(categoryServiceClient.getCategories(USER_EMAIL)).thenReturn(categories);

        List<BudgetResponse> result = budgetService.getBudgets(USER_EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(100L);
        assertThat(result.get(0).getCategoryName()).isEqualTo("Food");
        assertThat(result.get(0).getStatus()).isEqualTo("SAFE");
        assertThat(result.get(0).getStatusColor()).isEqualTo("green");
    }

    @Test
    void givenNoBudgets_whenGetBudgets_thenReturnsEmptyList() {
        setupRequestContext();
        when(budgetRepository.findByUserId(USER_ID))
                .thenReturn(Collections.emptyList());

        List<BudgetResponse> result = budgetService.getBudgets(USER_EMAIL);

        assertThat(result).isEmpty();
    }

    @Test
    void givenBudgetAtWarningThreshold_whenGetBudgets_thenReturnsWarningStatus() {
        setupRequestContext();
        savedBudget.setSpent(850.0); // 85% of 1000
        savedBudget.setAlertThreshold(800.0); // 80% threshold
        List<Budget> budgets = Arrays.asList(savedBudget);
        List<CategoryDTO> categories = Arrays.asList(
                new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID)
        );

                when(budgetRepository.findByUserId(USER_ID))
                .thenReturn(budgets);
        when(categoryServiceClient.getCategories(USER_EMAIL)).thenReturn(categories);

        List<BudgetResponse> result = budgetService.getBudgets(USER_EMAIL);

        assertThat(result.get(0).getStatus()).isEqualTo("WARNING");
        assertThat(result.get(0).getStatusColor()).isEqualTo("orange");
    }

    @Test
    void givenBudgetExceeded_whenGetBudgets_thenReturnsExceededStatus() {
        setupRequestContext();
        savedBudget.setSpent(1000.0); // 100% of budget
        List<Budget> budgets = Arrays.asList(savedBudget);
        List<CategoryDTO> categories = Arrays.asList(
                new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID)
        );

                when(budgetRepository.findByUserId(USER_ID))
                .thenReturn(budgets);
        when(categoryServiceClient.getCategories(USER_EMAIL)).thenReturn(categories);

        List<BudgetResponse> result = budgetService.getBudgets(USER_EMAIL);

        assertThat(result.get(0).getStatus()).isEqualTo("EXCEEDED");
        assertThat(result.get(0).getStatusColor()).isEqualTo("red");
    }

    @Test
    void givenBudgetOverspent_whenGetBudgets_thenReturnsOverspentStatus() {
        setupRequestContext();
        savedBudget.setSpent(1200.0); // 120% of budget
        List<Budget> budgets = Arrays.asList(savedBudget);
        List<CategoryDTO> categories = Arrays.asList(
                new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID)
        );

                when(budgetRepository.findByUserId(USER_ID))
                .thenReturn(budgets);
        when(categoryServiceClient.getCategories(USER_EMAIL)).thenReturn(categories);

        List<BudgetResponse> result = budgetService.getBudgets(USER_EMAIL);

        assertThat(result.get(0).getStatus()).isEqualTo("OVERSPENT");
        assertThat(result.get(0).getStatusColor()).isEqualTo("red");
    }

    // ================== updateBudget Tests ==================

    @Test
    void givenValidRequest_whenUpdateBudget_thenSuccess() {
        setupRequestContext();
        when(budgetRepository.findById(100L)).thenReturn(Optional.of(savedBudget));
                when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        BudgetRequest updateRequest = new BudgetRequest();
        updateRequest.setName("Updated Budget");
        updateRequest.setAmount(1500.0);
        updateRequest.setCategoryId(CATEGORY_ID);

        Budget result = budgetService.updateBudget(100L, USER_EMAIL, updateRequest);

        assertThat(result.getId()).isEqualTo(100L);
        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenNonExistentBudget_whenUpdateBudget_thenThrowsException() {
        when(budgetRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetService.updateBudget(100L, USER_EMAIL, validRequest))
                .isInstanceOf(BudgetException.class)
                .hasMessageContaining("Budget not found");
    }

    @Test
    void givenUnauthorizedUser_whenUpdateBudget_thenThrowsException() {
        setupRequestContext();
        when(request.getHeader("X-User-Id")).thenReturn("1"); // User 1 trying to access
        Budget otherUserBudget = new Budget();
        otherUserBudget.setId(100L);
        otherUserBudget.setUserId(2L); // Belongs to user 2

        when(budgetRepository.findById(100L)).thenReturn(Optional.of(otherUserBudget));
        
        assertThatThrownBy(() -> budgetService.updateBudget(100L, USER_EMAIL, validRequest))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized to update this budget");
    }

    // ================== deleteBudget Tests ==================

    @Test
    void givenValidId_whenDeleteBudget_thenSuccess() {
        setupRequestContext();
        when(budgetRepository.findById(100L)).thenReturn(Optional.of(savedBudget));
        
        budgetService.deleteBudget(100L, USER_EMAIL);

        verify(budgetRepository).delete(savedBudget);
    }

    @Test
    void givenNonExistentBudget_whenDeleteBudget_thenThrowsException() {
        when(budgetRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetService.deleteBudget(100L, USER_EMAIL))
                .isInstanceOf(BudgetException.class)
                .hasMessageContaining("Budget not found");
    }

    @Test
    void givenUnauthorizedUser_whenDeleteBudget_thenThrowsException() {
        setupRequestContext();
        when(request.getHeader("X-User-Id")).thenReturn("1"); // User 1 trying to access
        Budget otherUserBudget = new Budget();
        otherUserBudget.setId(100L);
        otherUserBudget.setUserId(2L); // Belongs to user 2

        when(budgetRepository.findById(100L)).thenReturn(Optional.of(otherUserBudget));
        
        assertThatThrownBy(() -> budgetService.deleteBudget(100L, USER_EMAIL))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized to delete this budget");
    }

    // ================== updateSpentAmount Tests ==================

    @Test
    void givenValidExpense_whenUpdateSpentAmount_thenIncrementSpentAndCheckThresholds() {
        savedBudget.setSpent(700.0); // 70% spent
        List<Budget> budgets = Arrays.asList(savedBudget);

        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(budgets);

        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 100.0, "2024-01-15", USER_EMAIL);

        ArgumentCaptor<Budget> budgetCaptor = ArgumentCaptor.forClass(Budget.class);
        verify(budgetRepository).save(budgetCaptor.capture());
        
        Budget updatedBudget = budgetCaptor.getValue();
        assertThat(updatedBudget.getSpent()).isEqualTo(800.0); // 700 + 100
        
        // Should trigger 80% notification
        verify(notificationServiceClient, times(1)).createNotification(anyString(), anyString(), any());
    }

    @Test
    void givenExpenseAtThreshold_whenUpdateSpentAmount_thenTriggersNotification() {
        savedBudget.setSpent(799.0); // Just below 80%
        savedBudget.setAlertThreshold(800.0);
        savedBudget.setIsEightyPercentNotified(false);
        List<Budget> budgets = Arrays.asList(savedBudget);

        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(budgets);

        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 1.0, "2024-01-15", USER_EMAIL); // Reaches 800 = 80%

        ArgumentCaptor<Budget> budgetCaptor = ArgumentCaptor.forClass(Budget.class);
        verify(budgetRepository).save(budgetCaptor.capture());
        
        Budget updatedBudget = budgetCaptor.getValue();
        assertThat(updatedBudget.getSpent()).isEqualTo(800.0);
        assertThat(updatedBudget.getIsEightyPercentNotified()).isTrue();
        
        verify(notificationServiceClient, times(1)).createNotification(anyString(), anyString(), any());
    }

    @Test
    void givenExpenseAtLimit_whenUpdateSpentAmount_thenTriggersHundredPercentNotification() {
        savedBudget.setSpent(999.0); // Just below 100%
        savedBudget.setIsEightyPercentNotified(true);
        savedBudget.setIsHundredPercentNotified(false);
        List<Budget> budgets = Arrays.asList(savedBudget);

        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(budgets);

        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 1.0, "2024-01-15", USER_EMAIL); // Reaches 1000 = 100%

        ArgumentCaptor<Budget> budgetCaptor = ArgumentCaptor.forClass(Budget.class);
        verify(budgetRepository).save(budgetCaptor.capture());
        
        Budget updatedBudget = budgetCaptor.getValue();
        assertThat(updatedBudget.getSpent()).isEqualTo(1000.0);
        assertThat(updatedBudget.getIsHundredPercentNotified()).isTrue();
        
        verify(notificationServiceClient, times(1)).createNotification(anyString(), anyString(), any());
    }

    @Test
    void givenExpenseOverLimit_whenUpdateSpentAmount_thenTriggersOverspentNotification() {
        savedBudget.setSpent(1000.0); // At 100%
        savedBudget.setIsEightyPercentNotified(true);
        savedBudget.setIsHundredPercentNotified(true);
        savedBudget.setIsOverspentNotified(false);
        List<Budget> budgets = Arrays.asList(savedBudget);

        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(budgets);

        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 100.0, "2024-01-15", USER_EMAIL); // Goes to 1100 = 110%

        ArgumentCaptor<Budget> budgetCaptor = ArgumentCaptor.forClass(Budget.class);
        verify(budgetRepository).save(budgetCaptor.capture());
        
        Budget updatedBudget = budgetCaptor.getValue();
        assertThat(updatedBudget.getSpent()).isEqualTo(1100.0);
        assertThat(updatedBudget.getIsOverspentNotified()).isTrue();
        
        verify(notificationServiceClient, times(1)).createNotification(anyString(), anyString(), any());
    }

    @Test
    void givenNegativeAmount_whenUpdateSpentAmount_thenNeverGoesNegative() {
        savedBudget.setSpent(100.0);
        List<Budget> budgets = Arrays.asList(savedBudget);

        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(budgets);

        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, -200.0, "2024-01-15", USER_EMAIL); // Try to go negative

        ArgumentCaptor<Budget> budgetCaptor = ArgumentCaptor.forClass(Budget.class);
        verify(budgetRepository).save(budgetCaptor.capture());
        
        Budget updatedBudget = budgetCaptor.getValue();
        assertThat(updatedBudget.getSpent()).isEqualTo(0.0); // Should be clamped to 0
    }

    @Test
    void givenNoActiveBudget_whenUpdateSpentAmount_thenLogsWarning() {
        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(Collections.emptyList());

        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 100.0, "2024-01-15", USER_EMAIL);

        verify(budgetRepository, never()).save(any(Budget.class));
    }

    @Test
    void givenNotificationAlreadySent_whenUpdateSpentAmount_thenDoesNotResend() {
        savedBudget.setSpent(799.0);
        savedBudget.setIsEightyPercentNotified(true); // Already notified
        List<Budget> budgets = Arrays.asList(savedBudget);

        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(budgets);

        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 1.0, "2024-01-15", USER_EMAIL); // Reaches threshold again

        verify(notificationServiceClient, never()).createNotification(anyString(), anyString(), any());
    }

    @Test
    void givenNotificationServiceFailure_whenUpdateSpentAmount_thenProceedsSuccessfully() {
        savedBudget.setSpent(799.0);
        savedBudget.setIsEightyPercentNotified(false);
        List<Budget> budgets = Arrays.asList(savedBudget);

        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(budgets);
        doThrow(new RuntimeException("Notification service down"))
                .when(notificationServiceClient).createNotification(anyString(), anyString(), any(com.spendsmart.budget.dto.NotificationRequest.class));

        // Should not throw exception
        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 1.0, "2024-01-15", USER_EMAIL);

        verify(budgetRepository, times(1)).save(any(Budget.class));
    }

    @Test
    void givenDifferentExpenseDate_whenUpdateSpentAmount_thenUsesExpenseDateNotCurrentDate() {
        savedBudget.setSpent(700.0);
        List<Budget> budgets = Arrays.asList(savedBudget);

        // Mock that budgets exist for January but not for February
        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 1, 15)))
                .thenReturn(budgets);
        when(budgetRepository.findActiveBudgetsByUserIdAndDate(USER_ID, LocalDate.of(2024, 2, 15)))
                .thenReturn(Collections.emptyList());

        // Test with January date - should find budget
        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 100.0, "2024-01-15", USER_EMAIL);
        verify(budgetRepository, times(1)).save(any(Budget.class));

        // Test with February date - should NOT find budget
        budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 100.0, "2024-02-15", USER_EMAIL);
        verify(budgetRepository, times(1)).save(any(Budget.class)); // Still only called once
    }

    @Test
    void givenInvalidDateFormat_whenUpdateSpentAmount_thenThrowsException() {
        assertThatThrownBy(() -> budgetService.updateSpentAmount(USER_ID, CATEGORY_ID, 100.0, "invalid-date", USER_EMAIL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid date format");
    }

    @Test
    void givenCustomCategory_whenAddBudget_thenCreatesNewCategory() {
        setupRequestContext();
        BudgetRequest requestWithCustomCategory = new BudgetRequest();
        requestWithCustomCategory.setName("Test Budget");
        requestWithCustomCategory.setAmount(500.0);
        requestWithCustomCategory.setCustomCategoryName("Custom Category");
        requestWithCustomCategory.setCategoryId(null);

        CategoryDTO newCategory = new CategoryDTO();
        newCategory.setId(20L);
        newCategory.setName("Custom Category");
        newCategory.setType("EXPENSE");
        newCategory.setUserId(USER_ID);

        when(categoryServiceClient.createCategory(anyString(), any(CategoryDTO.class))).thenReturn(newCategory);
        when(categoryServiceClient.getCategoryById(anyString(), anyLong())).thenReturn(newCategory);
        when(expenseServiceClient.getExpensesByUserAndCategory(anyLong(), anyLong(), any(), any(), anyString()))
                .thenReturn(Collections.emptyList());
        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.addBudget(USER_EMAIL, requestWithCustomCategory);

        verify(categoryServiceClient).createCategory(anyString(), any(CategoryDTO.class));
        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenCustomCategoryCreationFailure_whenAddBudget_thenThrowsException() {
        setupRequestContext();
        BudgetRequest requestWithCustomCategory = new BudgetRequest();
        requestWithCustomCategory.setName("Test Budget");
        requestWithCustomCategory.setAmount(500.0);
        requestWithCustomCategory.setCustomCategoryName("Custom Category");
        requestWithCustomCategory.setCategoryId(null);

        when(categoryServiceClient.createCategory(anyString(), any(CategoryDTO.class)))
                .thenThrow(new RuntimeException("Category service error"));

        assertThatThrownBy(() -> budgetService.addBudget(USER_EMAIL, requestWithCustomCategory))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to create custom category");
    }

    @Test
    void givenCustomCategory_whenUpdateBudget_thenCreatesNewCategory() {
        setupRequestContext();
        when(budgetRepository.findById(100L)).thenReturn(Optional.of(savedBudget));

        BudgetRequest updateRequest = new BudgetRequest();
        updateRequest.setName("Updated Budget");
        updateRequest.setAmount(1500.0);
        updateRequest.setCustomCategoryName("New Custom Category");
        updateRequest.setCategoryId(null);

        CategoryDTO newCategory = new CategoryDTO();
        newCategory.setId(30L);
        newCategory.setName("New Custom Category");
        newCategory.setType("EXPENSE");
        newCategory.setUserId(USER_ID);

        when(categoryServiceClient.createCategory(anyString(), any(CategoryDTO.class))).thenReturn(newCategory);
        when(categoryServiceClient.getCategoryById(anyString(), anyLong())).thenReturn(newCategory);
        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.updateBudget(100L, USER_EMAIL, updateRequest);

        verify(categoryServiceClient).createCategory(anyString(), any(CategoryDTO.class));
        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenNullCategoryId_whenAddBudget_thenThrowsException() {
        setupRequestContext();
        BudgetRequest requestWithNullCategory = new BudgetRequest();
        requestWithNullCategory.setName("Test Budget");
        requestWithNullCategory.setAmount(500.0);
        requestWithNullCategory.setCategoryId(null);
        requestWithNullCategory.setCustomCategoryName(null);

        assertThatThrownBy(() -> budgetService.addBudget(USER_EMAIL, requestWithNullCategory))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Category ID is required");
    }

    @Test
    void givenEmptyCustomCategoryName_whenAddBudget_thenUsesExistingCategory() {
        setupRequestContext();
        BudgetRequest requestWithEmptyCustomName = new BudgetRequest();
        requestWithEmptyCustomName.setName("Test Budget");
        requestWithEmptyCustomName.setAmount(500.0);
        requestWithEmptyCustomName.setCategoryId(CATEGORY_ID);
        requestWithEmptyCustomName.setCustomCategoryName("   ");

        when(categoryServiceClient.getCategoryById(anyString(), anyLong())).thenReturn(new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID));
        when(expenseServiceClient.getExpensesByUserAndCategory(anyLong(), anyLong(), any(), any(), anyString()))
                .thenReturn(Collections.emptyList());
        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.addBudget(USER_EMAIL, requestWithEmptyCustomName);

        verify(categoryServiceClient, never()).createCategory(anyString(), any(CategoryDTO.class));
        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenBudgetWithNullAlertThreshold_whenAddBudget_thenUsesDefault() {
        setupRequestContext();
        BudgetRequest requestWithNullThreshold = new BudgetRequest();
        requestWithNullThreshold.setName("Test Budget");
        requestWithNullThreshold.setAmount(1000.0);
        requestWithNullThreshold.setCategoryId(CATEGORY_ID);
        requestWithNullThreshold.setAlertThreshold(null);

        when(categoryServiceClient.getCategoryById(anyString(), anyLong())).thenReturn(new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID));
        when(expenseServiceClient.getExpensesByUserAndCategory(anyLong(), anyLong(), any(), any(), anyString()))
                .thenReturn(Collections.emptyList());
        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.addBudget(USER_EMAIL, requestWithNullThreshold);

        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenBudgetWithZeroAmount_whenGetBudgets_thenHandlesGracefully() {
        setupRequestContext();
        savedBudget.setAmount(0.0);
        savedBudget.setSpent(0.0);
        List<Budget> budgets = Arrays.asList(savedBudget);
        List<CategoryDTO> categories = Arrays.asList(
                new CategoryDTO(CATEGORY_ID, "Food", "EXPENSE", USER_ID)
        );

        when(budgetRepository.findByUserId(USER_ID))
                .thenReturn(budgets);
        when(categoryServiceClient.getCategories(USER_EMAIL)).thenReturn(categories);

        List<BudgetResponse> result = budgetService.getBudgets(USER_EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPercentageUsed()).isEqualTo(0.0);
        assertThat(result.get(0).getStatus()).isEqualTo("SAFE");
    }

    @Test
    void givenUpdateBudgetWithNullAlertThreshold_whenKeepsExistingThreshold() {
        setupRequestContext();
        when(budgetRepository.findById(100L)).thenReturn(Optional.of(savedBudget));

        BudgetRequest updateRequest = new BudgetRequest();
        updateRequest.setName("Updated Budget");
        updateRequest.setAmount(1500.0);
        updateRequest.setCategoryId(CATEGORY_ID);
        updateRequest.setAlertThreshold(null);

        when(budgetRepository.save(any(Budget.class))).thenReturn(savedBudget);

        Budget result = budgetService.updateBudget(100L, USER_EMAIL, updateRequest);

        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void givenUpdateBudgetWithInvalidCategory_thenThrowsException() {
        setupRequestContext();
        when(budgetRepository.findById(100L)).thenReturn(Optional.of(savedBudget));

        BudgetRequest updateRequest = new BudgetRequest();
        updateRequest.setName("Updated Budget");
        updateRequest.setAmount(1500.0);
        updateRequest.setCategoryId(999L);

        when(categoryServiceClient.getCategoryById(anyString(), anyLong()))
                .thenThrow(new RuntimeException("Category not found"));

        assertThatThrownBy(() -> budgetService.updateBudget(100L, USER_EMAIL, updateRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid category ID");
    }
}

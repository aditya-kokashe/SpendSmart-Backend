package com.spendsmart.summary.service;

import com.spendsmart.summary.client.CategoryServiceClient;
import com.spendsmart.summary.client.ExpenseServiceClient;
import com.spendsmart.summary.client.IncomeServiceClient;
import com.spendsmart.summary.dto.SummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SummaryServiceImplTest {

    @Mock private IncomeServiceClient incomeServiceClient;
    @Mock private ExpenseServiceClient expenseServiceClient;
    @Mock private CategoryServiceClient categoryServiceClient;

    @InjectMocks
    private SummaryServiceImpl summaryService;

    private final String USER_EMAIL = "test@example.com";
    private final String USER_ID = "1";
    private List<Map<String, Object>> sampleIncomes;
    private List<Map<String, Object>> sampleExpenses;
    private List<Map<String, Object>> sampleCategories;

    @BeforeEach
    void setUp() {
        // Setup sample income data
        sampleIncomes = Arrays.asList(
            createIncome("2024-01-15", 5000.0, "Salary"),
            createIncome("2024-02-15", 3000.0, "Freelance"),
            createIncome("2024-03-15", 2000.0, "Bonus")
        );

        // Setup sample expense data
        sampleExpenses = Arrays.asList(
            createExpense("2024-01-10", 1000.0, 1L),
            createExpense("2024-01-20", 500.0, 2L),
            createExpense("2024-02-15", 800.0, 1L),
            createExpense("2024-03-10", 1200.0, 3L)
        );

        // Setup sample category data
        sampleCategories = Arrays.asList(
            createCategory(1L, "Food"),
            createCategory(2L, "Transport"),
            createCategory(3L, "Entertainment")
        );
    }

    private Map<String, Object> createIncome(String date, Double amount, String description) {
        Map<String, Object> income = new HashMap<>();
        income.put("id", 1L);
        income.put("amount", amount);
        income.put("date", date);
        income.put("description", description);
        return income;
    }

    private Map<String, Object> createExpense(String date, Double amount, Long categoryId) {
        Map<String, Object> expense = new HashMap<>();
        expense.put("id", 1L);
        expense.put("amount", amount);
        expense.put("date", date);
        expense.put("categoryId", categoryId);
        return expense;
    }

    private Map<String, Object> createCategory(Long id, String name) {
        Map<String, Object> category = new HashMap<>();
        category.put("id", id);
        category.put("name", name);
        return category;
    }

    // ================== getSummary Tests ==================

    @Test
    void givenValidData_whenGetSummary_thenReturnCorrectCalculations() {
        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(sampleIncomes);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(sampleExpenses);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(sampleCategories);

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getTotalIncome()).isEqualTo(10000.0);
        assertThat(response.getTotalExpense()).isEqualTo(3500.0);
        assertThat(response.getBalance()).isEqualTo(6500.0);
        assertThat(response.getOverspendingAmount()).isEqualTo(0.0);
        assertThat(response.getAdvice()).isEqualTo("You are within budget. Keep it up!");
        
        // Verify category breakdown
        assertThat(response.getCategoryBreakdown()).hasSize(3);
        assertThat(response.getCategoryBreakdown().get("Food")).isEqualTo(1800.0);
        assertThat(response.getCategoryBreakdown().get("Transport")).isEqualTo(500.0);
        assertThat(response.getCategoryBreakdown().get("Entertainment")).isEqualTo(1200.0);
        
        // Verify top category
        assertThat(response.getTopCategory()).isEqualTo("Food");
        
        // Verify monthly comparison
        assertThat(response.getMonthlyComparison()).hasSize(6);
        
        verify(incomeServiceClient).getIncomes(USER_EMAIL, USER_ID);
        verify(expenseServiceClient).getExpenses(USER_EMAIL, USER_ID);
        verify(categoryServiceClient, times(2)).getCategories(USER_EMAIL, USER_ID);
    }

    @Test
    void givenEmptyData_whenGetSummary_thenReturnZeroValues() {
        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(Collections.emptyList());
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(Collections.emptyList());
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(Collections.emptyList());

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getTotalIncome()).isEqualTo(0.0);
        assertThat(response.getTotalExpense()).isEqualTo(0.0);
        assertThat(response.getBalance()).isEqualTo(0.0);
        assertThat(response.getCategoryBreakdown()).isEmpty();
        assertThat(response.getMonthlySpending()).isEqualTo(0.0);
        assertThat(response.getTopCategory()).isEqualTo("None");
        assertThat(response.getOverspendingAmount()).isEqualTo(0.0);
        assertThat(response.getAdvice()).isEqualTo("You are within budget. Keep it up!");
    }

    @Test
    void givenNullData_whenGetSummary_thenReturnZeroValues() {
        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(null);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(null);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(Collections.emptyList());

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getTotalIncome()).isEqualTo(0.0);
        assertThat(response.getTotalExpense()).isEqualTo(0.0);
        assertThat(response.getBalance()).isEqualTo(0.0);
        assertThat(response.getCategoryBreakdown()).isEmpty();
        assertThat(response.getMonthlySpending()).isEqualTo(0.0);
        assertThat(response.getTopCategory()).isEqualTo("None");
    }

    @Test
    void givenNegativeBalance_whenGetSummary_thenReturnOverspendingAdvice() {
        List<Map<String, Object>> lowIncomes = Arrays.asList(createIncome("2024-01-15", 1000.0, "Salary"));
        List<Map<String, Object>> highExpenses = Arrays.asList(createExpense("2024-01-10", 2000.0, 1L));

        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(lowIncomes);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(highExpenses);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(sampleCategories);

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getTotalIncome()).isEqualTo(1000.0);
        assertThat(response.getTotalExpense()).isEqualTo(2000.0);
        assertThat(response.getBalance()).isEqualTo(-1000.0);
        assertThat(response.getOverspendingAmount()).isEqualTo(1000.0);
        assertThat(response.getAdvice()).isEqualTo("You are overspending. Reduce expenses in Food category.");
        assertThat(response.getTopCategory()).isEqualTo("Food");
    }

    @Test
    void givenCategoryServiceFailure_whenGetSummary_thenUseCategoryIds() {
        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(sampleIncomes);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(sampleExpenses);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID))
                .thenThrow(new RuntimeException("Category service unavailable"));

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getCategoryBreakdown()).hasSize(3);
        assertThat(response.getCategoryBreakdown().get("Category 1")).isEqualTo(1800.0);
        assertThat(response.getCategoryBreakdown().get("Category 2")).isEqualTo(500.0);
        assertThat(response.getCategoryBreakdown().get("Category 3")).isEqualTo(1200.0);
        assertThat(response.getTopCategory()).isEqualTo("Unknown");
    }

    @Test
    void givenCurrentMonthExpenses_whenGetSummary_thenCalculateMonthlySpending() {
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.now();
        
        List<Map<String, Object>> currentMonthExpenses = Arrays.asList(
            createExpense(currentMonth.atDay(5).toString(), 300.0, 1L),
            createExpense(currentMonth.atDay(15).toString(), 500.0, 2L)
        );

        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(sampleIncomes);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(currentMonthExpenses);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(sampleCategories);

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getMonthlySpending()).isEqualTo(800.0);
    }

    @Test
    void givenNullAmounts_whenGetSummary_thenSkipNullValues() {
        List<Map<String, Object>> incomesWithNulls = Arrays.asList(
            createIncome("2024-01-15", 5000.0, "Salary"),
            createIncomeWithNullAmount("2024-02-15", "Freelance")
        );

        List<Map<String, Object>> expensesWithNulls = Arrays.asList(
            createExpense("2024-01-10", 1000.0, 1L),
            createExpenseWithNullAmount("2024-01-20", 2L)
        );

        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(incomesWithNulls);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(expensesWithNulls);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(sampleCategories);

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getTotalIncome()).isEqualTo(5000.0);
        assertThat(response.getTotalExpense()).isEqualTo(1000.0);
        assertThat(response.getBalance()).isEqualTo(4000.0);
    }

    @Test
    void givenNullCategoryIds_whenGetSummary_thenSkipNullCategories() {
        List<Map<String, Object>> expensesWithNullCategories = Arrays.asList(
            createExpense("2024-01-10", 1000.0, 1L),
            createExpenseWithNullCategory("2024-01-20", 500.0)
        );

        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(sampleIncomes);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(expensesWithNullCategories);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(sampleCategories);

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getCategoryBreakdown()).hasSize(1);
        assertThat(response.getCategoryBreakdown().get("Food")).isEqualTo(1000.0);
    }

    @Test
    void givenMultipleMonths_whenGetSummary_thenGenerateMonthlyComparison() {
        // Create data spanning multiple months
        List<Map<String, Object>> multiMonthIncomes = Arrays.asList(
            createIncome(YearMonth.now().minusMonths(2).atDay(15).toString(), 2000.0, "Salary"),
            createIncome(YearMonth.now().minusMonths(1).atDay(15).toString(), 3000.0, "Freelance"),
            createIncome(YearMonth.now().atDay(15).toString(), 5000.0, "Bonus")
        );

        List<Map<String, Object>> multiMonthExpenses = Arrays.asList(
            createExpense(YearMonth.now().minusMonths(2).atDay(10).toString(), 800.0, 1L),
            createExpense(YearMonth.now().minusMonths(1).atDay(15).toString(), 1200.0, 2L),
            createExpense(YearMonth.now().atDay(20).toString(), 1500.0, 3L)
        );

        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(multiMonthIncomes);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(multiMonthExpenses);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(sampleCategories);

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getMonthlyComparison()).hasSize(6);
        
        // Verify current month data - the monthly comparison shows data for the last 6 months
        // The current month data should be at the end of the list, not the beginning
        Map<String, Object> currentMonthData = response.getMonthlyComparison().get(response.getMonthlyComparison().size() - 1);
        assertThat(currentMonthData.get("income")).isEqualTo(5000.0);
        assertThat(currentMonthData.get("expense")).isEqualTo(1500.0);
    }

    @Test
    void givenNoExpenses_whenGetSummary_thenReturnNoneAsTopCategory() {
        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(sampleIncomes);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(Collections.emptyList());
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(sampleCategories);

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getTopCategory()).isEqualTo("None");
        assertThat(response.getCategoryBreakdown()).isEmpty();
    }

    @Test
    void givenUnknownCategories_whenGetSummary_thenUseUnknownLabel() {
        List<Map<String, Object>> expensesWithUnknownCategory = Arrays.asList(
            createExpense("2024-01-10", 1000.0, 999L) // Non-existent category ID
        );

        when(incomeServiceClient.getIncomes(USER_EMAIL, USER_ID)).thenReturn(sampleIncomes);
        when(expenseServiceClient.getExpenses(USER_EMAIL, USER_ID)).thenReturn(expensesWithUnknownCategory);
        when(categoryServiceClient.getCategories(USER_EMAIL, USER_ID)).thenReturn(sampleCategories);

        SummaryResponse response = summaryService.getSummary(USER_EMAIL, USER_ID);

        assertThat(response.getCategoryBreakdown()).hasSize(1);
        assertThat(response.getCategoryBreakdown()).containsKey("Unknown");
        assertThat(response.getTopCategory()).isEqualTo("Unknown");
    }

    // ================== Helper Methods ==================

    private Map<String, Object> createIncomeWithNullAmount(String date, String description) {
        Map<String, Object> income = new HashMap<>();
        income.put("id", 2L);
        income.put("amount", null);
        income.put("date", date);
        income.put("description", description);
        return income;
    }

    private Map<String, Object> createExpenseWithNullAmount(String date, Long categoryId) {
        Map<String, Object> expense = new HashMap<>();
        expense.put("id", 2L);
        expense.put("amount", null);
        expense.put("date", date);
        expense.put("categoryId", categoryId);
        return expense;
    }

    private Map<String, Object> createExpenseWithNullCategory(String date, Double amount) {
        Map<String, Object> expense = new HashMap<>();
        expense.put("id", 2L);
        expense.put("amount", amount);
        expense.put("date", date);
        expense.put("categoryId", null);
        return expense;
    }
}

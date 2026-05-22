package com.spendsmart.income.service;

import com.spendsmart.income.client.CategoryServiceClient;
import com.spendsmart.income.client.RecurringServiceClient;
import com.spendsmart.income.dto.CategoryDTO;
import com.spendsmart.income.dto.IncomeRequest;
import com.spendsmart.income.entity.Income;
import com.spendsmart.income.repository.IncomeRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncomeServiceImplTest {

    @Mock private IncomeRepository incomeRepository;
    @Mock private CategoryServiceClient categoryServiceClient;
    @Mock private RecurringServiceClient recurringServiceClient;
    @Mock private HttpServletRequest request;
    @Mock private ServletRequestAttributes requestAttributes;

    @InjectMocks
    private IncomeServiceImpl incomeService;

    private final String USER_EMAIL = "test@example.com";
    private final Long USER_ID = 1L;
    private IncomeRequest validRequest;
    private Income savedIncome;

    @BeforeEach
    void setUp() {
        validRequest = new IncomeRequest();
        validRequest.setAmount(5000.0);
        validRequest.setCategoryId(10L);
        validRequest.setSource("SALARY");
        validRequest.setDescription("Monthly salary");
        validRequest.setDate(LocalDate.now());

        savedIncome = new Income();
        savedIncome.setId(100L);
        savedIncome.setUserId(USER_ID);
        savedIncome.setAmount(5000.0);
        savedIncome.setCategoryId(10L);
        savedIncome.setSource("SALARY");
        savedIncome.setDescription("Monthly salary");
        savedIncome.setDate(LocalDate.now());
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

    // ================== addIncome Tests ==================

    @Test
    void givenValidRequest_whenAddIncome_thenSuccess() {
        setupRequestContext();
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(incomeRepository.save(any(Income.class))).thenReturn(savedIncome);

        Income result = incomeService.addIncome(USER_EMAIL, validRequest);

        assertThat(result.getId()).isEqualTo(100L);
        verify(incomeRepository).save(any(Income.class));
    }

    @Test
    void givenCustomCategoryName_whenAddIncome_thenCreatesCategoryFirst() {
        setupRequestContext();
        validRequest.setCategoryId(null);
        validRequest.setCustomCategoryName("Custom Cat");
        
        CategoryDTO createdCategory = new CategoryDTO();
        createdCategory.setId(99L);

                when(categoryServiceClient.createCategory(eq(USER_EMAIL), any(CategoryDTO.class))).thenReturn(createdCategory);
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 99L)).thenReturn(createdCategory);
        when(incomeRepository.save(any(Income.class))).thenReturn(savedIncome);

        incomeService.addIncome(USER_EMAIL, validRequest);

        verify(categoryServiceClient).createCategory(eq(USER_EMAIL), any(CategoryDTO.class));
        verify(incomeRepository).save(any(Income.class));
    }

    @Test
    void givenInvalidCategory_whenAddIncome_thenThrowsException() {
        setupRequestContext();
        doThrow(new RuntimeException("Not found")).when(categoryServiceClient).getCategoryById(USER_EMAIL, 10L);

        assertThatThrownBy(() -> incomeService.addIncome(USER_EMAIL, validRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid category ID");
    }

    @Test
    void givenRecurringIncome_whenAddIncome_thenCreatesRecurringRule() {
        setupRequestContext();
        validRequest.setIsRecurring(true);
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(incomeRepository.save(any(Income.class))).thenReturn(savedIncome);
        doNothing().when(recurringServiceClient).createRecurringRule(eq(USER_EMAIL), eq(String.valueOf(USER_ID)), any(java.util.Map.class));

        incomeService.addIncome(USER_EMAIL, validRequest);

        verify(recurringServiceClient).createRecurringRule(eq(USER_EMAIL), eq(String.valueOf(USER_ID)), any(java.util.Map.class));
    }

    // ================== updateIncome Tests ==================

    @Test
    void givenValidRequest_whenUpdateIncome_thenSuccess() {
        setupRequestContext();
        when(incomeRepository.findById(100L)).thenReturn(Optional.of(savedIncome));
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(incomeRepository.save(any(Income.class))).thenReturn(savedIncome);

        Income result = incomeService.updateIncome(100L, USER_EMAIL, validRequest);

        assertThat(result.getId()).isEqualTo(100L);
        verify(incomeRepository).save(any(Income.class));
    }

    @Test
    void givenUnauthorizedUser_whenUpdateIncome_thenThrowsException() {
        setupRequestContext();
        when(request.getHeader("X-User-Id")).thenReturn("2"); // Different user ID
        when(incomeRepository.findById(100L)).thenReturn(Optional.of(savedIncome)); // Belongs to user 1

        assertThatThrownBy(() -> incomeService.updateIncome(100L, USER_EMAIL, validRequest))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized");
    }

    // ================== deleteIncome Tests ==================

    @Test
    void givenValidId_whenDeleteIncome_thenSuccess() {
        setupRequestContext();
        when(incomeRepository.findById(100L)).thenReturn(Optional.of(savedIncome));

        incomeService.deleteIncome(100L, USER_EMAIL);

        verify(incomeRepository).delete(savedIncome);
    }

    @Test
    void givenUnauthorizedUser_whenDeleteIncome_thenThrowsException() {
        setupRequestContext();
        when(request.getHeader("X-User-Id")).thenReturn("2"); // Different user ID
        when(incomeRepository.findById(100L)).thenReturn(Optional.of(savedIncome));

        assertThatThrownBy(() -> incomeService.deleteIncome(100L, USER_EMAIL))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized");
    }

    // ================== getIncomes Tests ==================

    @Test
    void givenValidEmail_whenGetIncomes_thenReturnsList() {
        setupRequestContext();
        when(incomeRepository.findByUserId(USER_ID)).thenReturn(List.of(savedIncome));

        List<Income> incomes = incomeService.getIncomes(USER_EMAIL);

        assertThat(incomes).hasSize(1);
        assertThat(incomes.get(0).getId()).isEqualTo(100L);
    }

    @Test
    void givenNoIncomes_whenGetIncomes_thenReturnsEmptyList() {
        setupRequestContext();
        when(incomeRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());

        List<Income> incomes = incomeService.getIncomes(USER_EMAIL);

        assertThat(incomes).isEmpty();
    }

    @Test
    void givenEmptyCustomCategoryName_whenAddIncome_thenDoesNotCreateCategory() {
        setupRequestContext();
        validRequest.setCategoryId(10L);
        validRequest.setCustomCategoryName("   "); // Blank string
                when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(incomeRepository.save(any(Income.class))).thenReturn(savedIncome);

        incomeService.addIncome(USER_EMAIL, validRequest);

        verify(categoryServiceClient, never()).createCategory(anyString(), any(CategoryDTO.class));
    }

    // ================== getTotalIncome Tests ==================

    @Test
    void givenIncomesExist_whenGetTotalIncome_thenReturnsSum() {
        setupRequestContext();
        when(incomeRepository.findByUserId(USER_ID)).thenReturn(List.of(savedIncome));

        Double total = incomeService.getTotalIncome(USER_EMAIL);

        assertThat(total).isEqualTo(5000.0);
    }

    @Test
    void givenNoIncomes_whenGetTotalIncome_thenReturnsZero() {
        setupRequestContext();
        when(incomeRepository.findByUserId(USER_ID)).thenReturn(Collections.emptyList());

        Double total = incomeService.getTotalIncome(USER_EMAIL);

        assertThat(total).isEqualTo(0.0);
    }

    // ================== getAllIncomes Tests ==================

    @Test
    void whenGetAllIncomes_thenReturnsAllIncomes() {
        when(incomeRepository.findAll()).thenReturn(List.of(savedIncome));

        List<Income> incomes = incomeService.getAllIncomes();

        assertThat(incomes).hasSize(1);
        verify(incomeRepository).findAll();
    }

    // ================== getIncomeCount Tests ==================

    @Test
    void whenGetIncomeCount_thenReturnsCount() {
        when(incomeRepository.count()).thenReturn(5L);

        long count = incomeService.getIncomeCount();

        assertThat(count).isEqualTo(5L);
    }

    // ================== Failure Scenarios ==================

    @Test
    void givenCategoryCreationFailure_whenAddIncome_thenThrowsException() {
        setupRequestContext();
        validRequest.setCategoryId(null);
        validRequest.setCustomCategoryName("New Cat");
                when(categoryServiceClient.createCategory(eq(USER_EMAIL), any(CategoryDTO.class))).thenThrow(new RuntimeException("Feign error"));

        assertThatThrownBy(() -> incomeService.addIncome(USER_EMAIL, validRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to create custom category");
    }

    @Test
    void givenRecurringFailure_whenAddIncome_thenContinues() {
        setupRequestContext();
        validRequest.setIsRecurring(true);
        when(categoryServiceClient.getCategoryById(USER_EMAIL, 10L)).thenReturn(new CategoryDTO());
        when(incomeRepository.save(any(Income.class))).thenReturn(savedIncome);
        doThrow(new RuntimeException("Recurring error")).when(recurringServiceClient).createRecurringRule(anyString(), anyString(), any(java.util.Map.class));

        Income result = incomeService.addIncome(USER_EMAIL, validRequest);
        assertThat(result).isNotNull();
    }

    @Test
    void givenIncomeNotFound_whenUpdateIncome_thenThrowsException() {
        setupRequestContext();
        when(incomeRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> incomeService.updateIncome(100L, USER_EMAIL, validRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Income not found");
    }

    @Test
    void givenIncomeNotFound_whenDeleteIncome_thenThrowsException() {
        setupRequestContext();
        when(incomeRepository.findById(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> incomeService.deleteIncome(100L, USER_EMAIL))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Income not found");
    }
    @Test
    void givenCategoryCreationFailure_whenUpdateIncome_thenThrowsException() {
        setupRequestContext();
        validRequest.setCategoryId(null);
        validRequest.setCustomCategoryName("New Cat");
                when(incomeRepository.findById(100L)).thenReturn(Optional.of(savedIncome));
        when(categoryServiceClient.createCategory(eq(USER_EMAIL), any(CategoryDTO.class))).thenThrow(new RuntimeException("Feign error"));

        assertThatThrownBy(() -> incomeService.updateIncome(100L, USER_EMAIL, validRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to create custom category");
    }
}

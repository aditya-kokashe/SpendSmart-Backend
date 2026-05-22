package com.spendsmart.budget.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spendsmart.budget.dto.BudgetRequest;
import com.spendsmart.budget.dto.BudgetResponse;
import com.spendsmart.budget.entity.Budget;
import com.spendsmart.budget.repository.BudgetRepository;
import com.spendsmart.budget.service.BudgetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = BudgetController.class)
class BudgetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BudgetService budgetService;
    @MockBean
    private BudgetRepository budgetRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private BudgetRequest validRequest;
    private Budget sampleBudget;

    @BeforeEach
    void setUp() {
        validRequest = new BudgetRequest();
        validRequest.setName("Monthly Food Budget");
        validRequest.setAmount(1000.0);
        validRequest.setCategoryId(10L);
        validRequest.setAlertThreshold(800.0);
        validRequest.setStartDate(YearMonth.now().atDay(1));
        validRequest.setEndDate(YearMonth.now().atEndOfMonth());

        sampleBudget = new Budget();
        sampleBudget.setId(100L);
        sampleBudget.setName("Monthly Food Budget");
        sampleBudget.setAmount(1000.0);
        sampleBudget.setSpent(0.0);
        sampleBudget.setCategoryId(10L);
        sampleBudget.setAlertThreshold(800.0);
        sampleBudget.setStartDate(YearMonth.now().atDay(1));
        sampleBudget.setEndDate(YearMonth.now().atEndOfMonth());
    }

    @Test
    void givenValidRequest_whenCreateBudget_thenSuccess() throws Exception {
        when(budgetService.addBudget(anyString(), any(BudgetRequest.class))).thenReturn(sampleBudget);

        mockMvc.perform(post("/api/budgets")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("Monthly Food Budget"));
    }

    @Test
    void givenMissingEmailHeader_whenCreateBudget_thenThrowsException() throws Exception {
        mockMvc.perform(post("/api/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenValidEmail_whenGetBudgets_thenReturnsList() throws Exception {
        BudgetResponse response = new BudgetResponse();
        response.setId(100L);
        response.setName("Monthly Food Budget");
        response.setAmount(1000.0);
        response.setSpent(0.0);
        response.setCategoryName("Food");
        response.setPercentageUsed(0.0);
        response.setStatus("SAFE");
        response.setStatusColor("green");

        List<BudgetResponse> budgets = Arrays.asList(response);
        when(budgetService.getBudgets(anyString())).thenReturn(budgets);

        mockMvc.perform(get("/api/budgets")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].status").value("SAFE"));
    }

    @Test
    void givenValidRequest_whenUpdateBudget_thenSuccess() throws Exception {
        when(budgetService.updateBudget(anyLong(), anyString(), any(BudgetRequest.class))).thenReturn(sampleBudget);

        mockMvc.perform(put("/api/budgets/100")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100));
    }

    @Test
    void givenValidId_whenDeleteBudget_thenSuccess() throws Exception {
        mockMvc.perform(delete("/api/budgets/100")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenValidParameters_whenUpdateSpentAmount_thenSuccess() throws Exception {
        mockMvc.perform(put("/api/budgets/update-spent/1/10/100.50/2024-01-15")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenMissingEmailHeader_whenUpdateSpentAmount_thenThrowsException() throws Exception {
        mockMvc.perform(put("/api/budgets/update-spent/1/10/100.50/2024-01-15"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenNegativeAmount_whenUpdateSpentAmount_thenSuccess() throws Exception {
        mockMvc.perform(put("/api/budgets/update-spent/1/10/-50.25/2024-01-15")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenZeroAmount_whenUpdateSpentAmount_thenSuccess() throws Exception {
        mockMvc.perform(put("/api/budgets/update-spent/1/10/0.0/2024-01-15")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenLargeAmount_whenUpdateSpentAmount_thenSuccess() throws Exception {
        mockMvc.perform(put("/api/budgets/update-spent/1/10/999999.99/2024-01-15")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenInvalidPath_whenUpdateSpentAmount_thenReturns400() throws Exception {
        mockMvc.perform(put("/api/budgets/update-spent/invalid/10/100.50/2024-01-15")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isBadRequest());
    }
}

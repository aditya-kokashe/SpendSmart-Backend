package com.spendsmart.summary.controller;

import com.spendsmart.summary.dto.SummaryResponse;
import com.spendsmart.summary.service.SummaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = SummaryController.class, excludeAutoConfiguration = {
    org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
})
class SummaryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SummaryService summaryService;

    private SummaryResponse mockResponse;

    @BeforeEach
    void setUp() {
        mockResponse = new SummaryResponse();
        mockResponse.setTotalIncome(10000.0);
        mockResponse.setTotalExpense(3500.0);
        mockResponse.setBalance(6500.0);
        mockResponse.setCategoryBreakdown(new HashMap<>());
        mockResponse.setMonthlySpending(1500.0);
        mockResponse.setTopCategory("Food");
        mockResponse.setOverspendingAmount(0.0);
        mockResponse.setAdvice("You are within budget. Keep it up!");
    }

    @Test
    void givenValidEmail_whenGetSummary_thenReturnSummary() throws Exception {
        when(summaryService.getSummary(anyString(), anyString())).thenReturn(mockResponse);

        mockMvc.perform(get("/api/summary")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(10000.0))
                .andExpect(jsonPath("$.totalExpense").value(3500.0))
                .andExpect(jsonPath("$.balance").value(6500.0))
                .andExpect(jsonPath("$.monthlySpending").value(1500.0))
                .andExpect(jsonPath("$.topCategory").value("Food"))
                .andExpect(jsonPath("$.overspendingAmount").value(0.0))
                .andExpect(jsonPath("$.advice").value("You are within budget. Keep it up!"));
    }

    @Test
    void givenNullEmail_whenGetSummary_thenReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/summary"))
                .andExpect(status().is4xxClientError())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenEmptyEmail_whenGetSummary_thenReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/summary")
                        .header("X-User-Email", "")
                        .header("X-User-Id", "1"))
                .andExpect(status().is4xxClientError())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenServiceException_whenGetSummary_thenReturnsError() throws Exception {
        when(summaryService.getSummary(anyString(), anyString()))
                .thenThrow(new RuntimeException("Service unavailable"));

        mockMvc.perform(get("/api/summary")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().is4xxClientError())
                .andExpect(content().string(containsString("Service unavailable")));
    }

    @Test
    void givenNegativeBalance_whenGetSummary_thenReturnOverspendingData() throws Exception {
        SummaryResponse negativeBalanceResponse = new SummaryResponse();
        negativeBalanceResponse.setTotalIncome(1000.0);
        negativeBalanceResponse.setTotalExpense(2000.0);
        negativeBalanceResponse.setBalance(-1000.0);
        negativeBalanceResponse.setCategoryBreakdown(new HashMap<>());
        negativeBalanceResponse.setMonthlySpending(500.0);
        negativeBalanceResponse.setTopCategory("Entertainment");
        negativeBalanceResponse.setOverspendingAmount(1000.0);
        negativeBalanceResponse.setAdvice("You are overspending. Reduce expenses in Entertainment category.");

        when(summaryService.getSummary(anyString(), anyString())).thenReturn(negativeBalanceResponse);

        mockMvc.perform(get("/api/summary")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(1000.0))
                .andExpect(jsonPath("$.totalExpense").value(2000.0))
                .andExpect(jsonPath("$.balance").value(-1000.0))
                .andExpect(jsonPath("$.overspendingAmount").value(1000.0))
                .andExpect(jsonPath("$.advice").value("You are overspending. Reduce expenses in Entertainment category."));
    }

    @Test
    void givenCategoryBreakdown_whenGetSummary_thenReturnCategories() throws Exception {
        Map<String, Double> categories = new HashMap<>();
        categories.put("Food", 1500.0);
        categories.put("Transport", 800.0);
        categories.put("Entertainment", 1200.0);

        mockResponse.setCategoryBreakdown(categories);
        when(summaryService.getSummary(anyString(), anyString())).thenReturn(mockResponse);

        mockMvc.perform(get("/api/summary")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryBreakdown.Food").value(1500.0))
                .andExpect(jsonPath("$.categoryBreakdown.Transport").value(800.0))
                .andExpect(jsonPath("$.categoryBreakdown.Entertainment").value(1200.0));
    }
}

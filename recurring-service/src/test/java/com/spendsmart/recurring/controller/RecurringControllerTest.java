package com.spendsmart.recurring.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spendsmart.recurring.dto.RecurringRuleRequest;
import com.spendsmart.recurring.entity.RecurringRule;
import com.spendsmart.recurring.service.RecurringRuleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = RecurringController.class)
class RecurringControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RecurringRuleService recurringRuleService;

    @Autowired
    private ObjectMapper objectMapper;

    private RecurringRuleRequest validRequest;
    private RecurringRule sampleRule;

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

        sampleRule = new RecurringRule();
        sampleRule.setId(100L);
        sampleRule.setName("Monthly Salary");
        sampleRule.setType("INCOME");
        sampleRule.setAmount(5000.0);
        sampleRule.setCategoryId(1L);
        sampleRule.setFrequency("MONTHLY");
        sampleRule.setStartDate(LocalDate.now());
        sampleRule.setEndDate(LocalDate.now().plusMonths(12));
    }

    // ================== createRecurringRule Tests ==================

    @Test
    void givenValidRequest_whenCreateRecurringRule_thenSuccess() throws Exception {
        when(recurringRuleService.addRecurringRule(anyString(), any(Long.class), any(RecurringRuleRequest.class)))
                .thenReturn(sampleRule);

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("Monthly Salary"))
                .andExpect(jsonPath("$.type").value("INCOME"))
                .andExpect(jsonPath("$.amount").value(5000.0))
                .andExpect(jsonPath("$.frequency").value("MONTHLY"));
    }

    @Test
    void givenMissingEmailHeader_whenCreateRecurringRule_thenThrowsException() throws Exception {
        mockMvc.perform(post("/api/recurring")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().is4xxClientError())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenInvalidRequest_whenCreateRecurringRule_thenReturnsValidationError() throws Exception {
        RecurringRuleRequest invalidRequest = new RecurringRuleRequest();
        invalidRequest.setName(""); // Blank name
        invalidRequest.setType("INCOME");
        invalidRequest.setAmount(5000.0);
        invalidRequest.setCategoryId(1L);
        invalidRequest.setFrequency("MONTHLY");

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenNullAmount_whenCreateRecurringRule_thenReturnsValidationError() throws Exception {
        RecurringRuleRequest invalidRequest = new RecurringRuleRequest();
        invalidRequest.setName("Test Rule");
        invalidRequest.setType("EXPENSE");
        invalidRequest.setAmount(null); // Null amount
        invalidRequest.setCategoryId(1L);
        invalidRequest.setFrequency("WEEKLY");

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenNegativeAmount_whenCreateRecurringRule_thenReturnsValidationError() throws Exception {
        RecurringRuleRequest invalidRequest = new RecurringRuleRequest();
        invalidRequest.setName("Test Rule");
        invalidRequest.setType("EXPENSE");
        invalidRequest.setAmount(-100.0); // Negative amount
        invalidRequest.setCategoryId(1L);
        invalidRequest.setFrequency("WEEKLY");

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void givenBlankFrequency_whenCreateRecurringRule_thenReturnsValidationError() throws Exception {
        RecurringRuleRequest invalidRequest = new RecurringRuleRequest();
        invalidRequest.setName("Test Rule");
        invalidRequest.setType("EXPENSE");
        invalidRequest.setAmount(100.0);
        invalidRequest.setCategoryId(1L);
        invalidRequest.setFrequency(""); // Blank frequency

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().is5xxServerError());
    }

    // ================== getRecurringRules Tests ==================

    @Test
    void givenValidEmail_whenGetRecurringRules_thenReturnsList() throws Exception {
        List<RecurringRule> rules = Arrays.asList(sampleRule);
        when(recurringRuleService.getRecurringRules(any(Long.class))).thenReturn(rules);

        mockMvc.perform(get("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].name").value("Monthly Salary"))
                .andExpect(jsonPath("$[0].type").value("INCOME"));
    }

    @Test
    void givenNoRules_whenGetRecurringRules_thenReturnsEmptyList() throws Exception {
        when(recurringRuleService.getRecurringRules(any(Long.class))).thenReturn(Arrays.asList());

        mockMvc.perform(get("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void givenMissingEmailHeader_whenGetRecurringRules_thenThrowsException() throws Exception {
        mockMvc.perform(get("/api/recurring"))
                .andExpect(status().is4xxClientError())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    // ================== updateRecurringRule Tests ==================

    @Test
    void givenValidId_whenUpdateRecurringRule_thenSuccess() throws Exception {
        when(recurringRuleService.updateRecurringRule(anyLong(), any(Long.class), any(RecurringRuleRequest.class)))
                .thenReturn(sampleRule);

        mockMvc.perform(put("/api/recurring/100")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("Monthly Salary"));
    }

    @Test
    void givenNonExistentId_whenUpdateRecurringRule_thenReturns400() throws Exception {
        doThrow(new RuntimeException("Recurring rule not found"))
                .when(recurringRuleService).updateRecurringRule(anyLong(), any(Long.class), any(RecurringRuleRequest.class));

        mockMvc.perform(put("/api/recurring/999")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void givenMissingEmailHeader_whenUpdateRecurringRule_thenThrowsException() throws Exception {
        mockMvc.perform(put("/api/recurring/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().is4xxClientError())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenInvalidId_whenUpdateRecurringRule_thenReturns400() throws Exception {
        mockMvc.perform(put("/api/recurring/invalid")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().is4xxClientError());
    }

    // ================== deleteRecurringRule Tests ==================

    @Test
    void givenValidId_whenDeleteRecurringRule_thenSuccess() throws Exception {
        mockMvc.perform(delete("/api/recurring/100")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk());

        verify(recurringRuleService).deleteRecurringRule(100L, 1L);
    }

    @Test
    void givenNonExistentId_whenDeleteRecurringRule_thenReturns400() throws Exception {
        doThrow(new RuntimeException("Recurring rule not found"))
                .when(recurringRuleService).deleteRecurringRule(anyLong(), any(Long.class));

        mockMvc.perform(delete("/api/recurring/999")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void givenMissingEmailHeader_whenDeleteRecurringRule_thenThrowsException() throws Exception {
        mockMvc.perform(delete("/api/recurring/100"))
                .andExpect(status().is4xxClientError())
                .andExpect(content().string(containsString("Missing X-User-Email header")));
    }

    @Test
    void givenInvalidId_whenDeleteRecurringRule_thenReturns400() throws Exception {
        mockMvc.perform(delete("/api/recurring/invalid")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1"))
                .andExpect(status().is4xxClientError());
    }

    // ================== Edge Cases ==================

    @Test
    void givenDailyFrequency_whenCreateRecurringRule_thenSuccess() throws Exception {
        RecurringRuleRequest dailyRequest = new RecurringRuleRequest();
        dailyRequest.setName("Daily Coffee");
        dailyRequest.setType("EXPENSE");
        dailyRequest.setAmount(5.0);
        dailyRequest.setCategoryId(2L);
        dailyRequest.setFrequency("DAILY");

        RecurringRule dailyRule = new RecurringRule();
        dailyRule.setId(101L);
        dailyRule.setFrequency("DAILY");

        when(recurringRuleService.addRecurringRule(anyString(), any(Long.class), any(RecurringRuleRequest.class)))
                .thenReturn(dailyRule);

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dailyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.frequency").value("DAILY"));
    }

    @Test
    void givenWeeklyFrequency_whenCreateRecurringRule_thenSuccess() throws Exception {
        RecurringRuleRequest weeklyRequest = new RecurringRuleRequest();
        weeklyRequest.setName("Weekly Groceries");
        weeklyRequest.setType("EXPENSE");
        weeklyRequest.setAmount(200.0);
        weeklyRequest.setCategoryId(3L);
        weeklyRequest.setFrequency("WEEKLY");

        RecurringRule weeklyRule = new RecurringRule();
        weeklyRule.setId(102L);
        weeklyRule.setFrequency("WEEKLY");

        when(recurringRuleService.addRecurringRule(anyString(), any(Long.class), any(RecurringRuleRequest.class)))
                .thenReturn(weeklyRule);

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(weeklyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.frequency").value("WEEKLY"));
    }

    @Test
    void givenYearlyFrequency_whenCreateRecurringRule_thenSuccess() throws Exception {
        RecurringRuleRequest yearlyRequest = new RecurringRuleRequest();
        yearlyRequest.setName("Annual Insurance");
        yearlyRequest.setType("EXPENSE");
        yearlyRequest.setAmount(1200.0);
        yearlyRequest.setCategoryId(4L);
        yearlyRequest.setFrequency("YEARLY");

        RecurringRule yearlyRule = new RecurringRule();
        yearlyRule.setId(103L);
        yearlyRule.setFrequency("YEARLY");

        when(recurringRuleService.addRecurringRule(anyString(), any(Long.class), any(RecurringRuleRequest.class)))
                .thenReturn(yearlyRule);

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(yearlyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.frequency").value("YEARLY"));
    }

    @Test
    void givenServiceException_whenCreateRecurringRule_thenReturns400() throws Exception {
        when(recurringRuleService.addRecurringRule(anyString(), any(Long.class), any(RecurringRuleRequest.class)))
                .thenThrow(new RuntimeException("Service unavailable"));

        mockMvc.perform(post("/api/recurring")
                        .header("X-User-Email", "test@example.com")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().is4xxClientError());
    }
}

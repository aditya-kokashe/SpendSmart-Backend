package com.spendsmart.income.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spendsmart.income.dto.IncomeRequest;
import com.spendsmart.income.entity.Income;
import com.spendsmart.income.service.IncomeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = IncomeController.class, excludeAutoConfiguration = {
    org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
})
@Import(com.spendsmart.income.exception.GlobalExceptionHandler.class)
class IncomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private IncomeService incomeService;

    @Autowired
    private ObjectMapper objectMapper;

    private IncomeRequest validRequest;
    private Income sampleIncome;

    @BeforeEach
    void setUp() {
        validRequest = new IncomeRequest();
        validRequest.setAmount(5000.0);
        validRequest.setCategoryId(10L);
        validRequest.setSource("SALARY");
        validRequest.setDescription("Monthly salary");
        validRequest.setDate(LocalDate.now());

        sampleIncome = new Income();
        sampleIncome.setId(100L);
        sampleIncome.setAmount(5000.0);
        sampleIncome.setCategoryId(10L);
        sampleIncome.setSource("SALARY");
        sampleIncome.setDescription("Monthly salary");
        sampleIncome.setDate(LocalDate.now());
    }

    @Test
    void givenValidRequest_whenAddIncome_thenSuccess() throws Exception {
        when(incomeService.addIncome(anyString(), any(IncomeRequest.class))).thenReturn(sampleIncome);

        mockMvc.perform(post("/api/incomes")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100));
    }

    @Test
    void givenValidEmail_whenGetIncomes_thenReturnsList() throws Exception {
        List<Income> incomes = List.of(sampleIncome);
        when(incomeService.getIncomes(anyString())).thenReturn(incomes);

        mockMvc.perform(get("/api/incomes")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(100));
    }

    @Test
    void givenValidEmail_whenGetTotalIncome_thenReturnsTotal() throws Exception {
        when(incomeService.getTotalIncome(anyString())).thenReturn(10000.0);

        mockMvc.perform(get("/api/incomes/total")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string("10000.0"));
    }

    @Test
    void givenValidRequest_whenUpdateIncome_thenSuccess() throws Exception {
        when(incomeService.updateIncome(any(), anyString(), any(IncomeRequest.class))).thenReturn(sampleIncome);

        mockMvc.perform(put("/api/incomes/100")
                        .header("X-User-Email", "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100));
    }

    @Test
    void givenValidId_whenDeleteIncome_thenSuccess() throws Exception {
        mockMvc.perform(delete("/api/incomes/100")
                        .header("X-User-Email", "test@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void givenAdminRole_whenGetAllIncomes_thenSuccess() throws Exception {
        List<Income> incomes = List.of(sampleIncome);
        when(incomeService.getAllIncomes()).thenReturn(incomes);

        mockMvc.perform(get("/api/incomes/admin/all")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void givenAdminRole_whenGetIncomeCount_thenSuccess() throws Exception {
        when(incomeService.getIncomeCount()).thenReturn(10L);

        mockMvc.perform(get("/api/incomes/admin/count")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(content().string("10"));
    }

    @Test
    void givenUserRole_whenGetAllIncomes_thenUnauthorized() throws Exception {
        mockMvc.perform(get("/api/incomes/admin/all")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void givenMissingRole_whenGetIncomeCount_thenUnauthorized() throws Exception {
        mockMvc.perform(get("/api/incomes/admin/count"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void givenEmptyEmailHeader_whenAddIncome_thenBadRequest() throws Exception {
        mockMvc.perform(post("/api/incomes")
                        .header("X-User-Email", "")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest());
    }
}

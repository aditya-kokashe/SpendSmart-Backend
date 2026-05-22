package com.spendsmart.expense.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.spendsmart.expense.dto.ExpenseRequest;
import com.spendsmart.expense.entity.Expense;
import com.spendsmart.expense.service.ExpenseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ExpenseController.class)
@AutoConfigureMockMvc(addFilters = false) // Disable security filters for unit test
@Import(com.spendsmart.expense.exception.GlobalExceptionHandler.class)
class ExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExpenseService expenseService;

    private ObjectMapper objectMapper;
    private ExpenseRequest validRequest;
    private Expense savedExpense;

    private final String USER_EMAIL = "test@example.com";

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        validRequest = new ExpenseRequest();
        validRequest.setAmount(100.0);
        validRequest.setCategoryId(1L);
        validRequest.setDescription("Test");
        validRequest.setPaymentMethod("CARD");
        validRequest.setDate(LocalDate.now());

        savedExpense = new Expense();
        savedExpense.setId(10L);
        savedExpense.setUserId(1L);
        savedExpense.setAmount(100.0);
    }

    // ================== POST /api/expenses ==================

    @Test
    void givenValidRequest_whenAddExpense_thenReturns200() throws Exception {
        when(expenseService.addExpense(eq(USER_EMAIL), any(ExpenseRequest.class))).thenReturn(savedExpense);

        mockMvc.perform(post("/api/expenses")
                        .header("X-User-Email", USER_EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L));
    }

    @Test
    void givenMissingEmailHeader_whenAddExpense_thenThrowsException() throws Exception {
        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest()); 
                // GlobalExceptionHandler turns RuntimeException into 400 Bad Request
    }

    @Test
    void givenInvalidRequest_whenAddExpense_thenReturns400() throws Exception {
        ExpenseRequest invalidRequest = new ExpenseRequest(); // Missing mandatory fields like amount

        mockMvc.perform(post("/api/expenses")
                        .header("X-User-Email", USER_EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }



    // ================== GET /api/expenses ==================

    @Test
    void givenValidEmail_whenGetExpenses_thenReturnsList() throws Exception {
        when(expenseService.getExpenses(USER_EMAIL)).thenReturn(List.of(savedExpense));

        mockMvc.perform(get("/api/expenses")
                        .header("X-User-Email", USER_EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L));
    }

    // ================== PUT /api/expenses/{id} ==================

    @Test
    void givenValidRequest_whenUpdateExpense_thenReturns200() throws Exception {
        when(expenseService.updateExpense(eq(10L), eq(USER_EMAIL), any(ExpenseRequest.class))).thenReturn(savedExpense);

        mockMvc.perform(put("/api/expenses/10")
                        .header("X-User-Email", USER_EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L));
    }

    // ================== DELETE /api/expenses/{id} ==================

    @Test
    void givenValidRequest_whenDeleteExpense_thenReturns200() throws Exception {
        mockMvc.perform(delete("/api/expenses/10")
                        .header("X-User-Email", USER_EMAIL))
                .andExpect(status().isOk());

        verify(expenseService).deleteExpense(10L, USER_EMAIL);
    }

    // ================== ADMIN Endpoints ==================

    @Test
    void givenValidAdminRole_whenGetAllExpenses_thenReturnsList() throws Exception {
        when(expenseService.getAllExpenses()).thenReturn(List.of(savedExpense));

        mockMvc.perform(get("/api/expenses/admin/all")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L));
    }

    @Test
    void givenInvalidRole_whenGetAllExpenses_thenThrowsSecurityException() throws Exception {
        mockMvc.perform(get("/api/expenses/admin/all")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isUnauthorized()); 
                // GlobalExceptionHandler turns SecurityException into 401 Unauthorized
    }

    @Test
    void givenMissingRole_whenGetExpenseCount_thenThrowsSecurityException() throws Exception {
        mockMvc.perform(get("/api/expenses/admin/count"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void givenValidAdminRole_whenGetExpenseCount_thenReturnsCount() throws Exception {
        when(expenseService.getExpenseCount()).thenReturn(5L);

        mockMvc.perform(get("/api/expenses/admin/count")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(5L));
    }
}

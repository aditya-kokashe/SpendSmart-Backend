package com.spendsmart.income.service;

import com.spendsmart.income.dto.IncomeRequest;
import com.spendsmart.income.entity.Income;

import java.util.List;

public interface IncomeService {

    Income addIncome(String userEmail, IncomeRequest request);

    List<Income> getIncomes(String userEmail);

    Double getTotalIncome(String userEmail);

    Income updateIncome(Long id, String userEmail, IncomeRequest request);

    void deleteIncome(Long id, String userEmail);

    List<Income> getAllIncomes();

    long getIncomeCount();
}
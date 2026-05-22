package com.spendsmart.summary.service;

import com.spendsmart.summary.dto.ExpenseActivityEvent;
import com.spendsmart.summary.entity.ExpenseActivityLog;

import java.util.List;

public interface ExpenseActivityLogService {
    ExpenseActivityLog saveExpenseActivity(ExpenseActivityEvent event);
    List<ExpenseActivityLog> getActivityLogs(String userEmail);
}

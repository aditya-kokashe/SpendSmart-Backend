package com.spendsmart.summary.repository;

import com.spendsmart.summary.entity.ExpenseActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExpenseActivityLogRepository extends JpaRepository<ExpenseActivityLog, Long> {
    List<ExpenseActivityLog> findByUserEmailOrderByEventTimeDesc(String userEmail);
}

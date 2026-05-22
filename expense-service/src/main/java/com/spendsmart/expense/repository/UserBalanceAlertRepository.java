package com.spendsmart.expense.repository;

import com.spendsmart.expense.entity.UserBalanceAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserBalanceAlertRepository extends JpaRepository<UserBalanceAlert, Long> {
    Optional<UserBalanceAlert> findByUserId(Long userId);
}

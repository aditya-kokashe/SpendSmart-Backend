package com.spendsmart.admin.dto;

import lombok.Data;

@Data
public class AdminDashboardResponse {
    private long totalUsers;
    private long activeUsers;
    private long inactiveUsers;
}

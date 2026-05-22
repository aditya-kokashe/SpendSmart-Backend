package com.spendsmart.admin.client;

import com.spendsmart.admin.dto.AnalyticsResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "analytics-service")
public interface AnalyticsServiceClient {

    @GetMapping("/api/summary/admin/dashboard")
    AnalyticsResponse getAdminDashboard(@RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Role") String role);
}

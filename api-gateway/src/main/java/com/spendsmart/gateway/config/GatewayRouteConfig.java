package com.spendsmart.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRouteConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
            .route("auth-service", r -> r.path("/api/auth/**")
                .uri("lb://auth-service"))
            
            .route("auth-service-oauth2", r -> r.path("/oauth2/**")
                .uri("lb://auth-service"))
            
            .route("auth-service-login-oauth2", r -> r.path("/login/oauth2/**")
                .uri("lb://auth-service"))
            
            .route("expense-service", r -> r.path("/api/expenses/**")
                .uri("lb://expense-service"))
            
            .route("budget-service", r -> r.path("/api/budgets/**")
                .uri("lb://budget-service"))
            
            .route("notification-service", r -> r.path("/api/notifications/**")
                .uri("lb://notification-service"))
            
            .route("income-service", r -> r.path("/api/incomes/**")
                .uri("lb://income-service"))
            
            .route("recurring-service", r -> r.path("/api/recurring/**")
                .uri("lb://recurring-service"))
            
            .route("payment-service", r -> r.path("/api/payments/**")
                .uri("lb://payment-service"))
            
            .route("category-service", r -> r.path("/api/categories/**")
                .uri("lb://category-service"))
            
            .route("analytics-service-summary", r -> r.path("/api/summary/**")
                .uri("lb://analytics-service"))

            .route("analytics-service-activity", r -> r.path("/api/analytics/**")
                .uri("lb://analytics-service"))

            .route("admin-service", r -> r.path("/api/admin/**")
                .uri("lb://admin-service"))
            
            .build();
    }
}

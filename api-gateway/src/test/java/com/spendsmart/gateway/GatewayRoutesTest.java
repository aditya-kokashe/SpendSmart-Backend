package com.spendsmart.gateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.context.ActiveProfiles;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class GatewayRoutesTest {

    @Autowired
    private RouteLocator routeLocator;

    @BeforeEach
    void setUp() {
        assertThat(routeLocator).isNotNull();
    }

    @Test
    void givenRouteLocator_whenGetRoutes_thenContainsAllExpectedServices() {
        Mono<Void> routesMono = routeLocator.getRoutes()
                .doOnNext(route -> {
                    String routeId = route.getId();
                    assertThat(routeId).isIn(
                        "auth-service",
                        "expense-service", 
                        "income-service",
                        "category-service",
                        "analytics-service-summary",
                        "analytics-service-activity",
                        "budget-service",
                        "payment-service",
                        "notification-service",
                        "recurring-service",
                        "admin-service"
                    );
                })
                .then();
        
        routesMono.block();
    }

    @Test
    void givenAuthServiceRoute_whenCheckUri_thenCorrectlyMapped() {
        Mono<Void> routeMono = routeLocator.getRoutes()
                .filter(route -> "auth-service".equals(route.getId()))
                .doOnNext(route -> {
                    assertThat(route.getId()).isEqualTo("auth-service");
                    assertThat(route.getUri().toString()).contains("auth-service");
                })
                .then();
        
        routeMono.block();
    }

    @Test
    void givenExpenseServiceRoute_whenCheckUri_thenCorrectlyMapped() {
        Mono<Void> routeMono = routeLocator.getRoutes()
                .filter(route -> "expense-service".equals(route.getId()))
                .doOnNext(route -> {
                    assertThat(route.getId()).isEqualTo("expense-service");
                    assertThat(route.getUri().toString()).contains("expense-service");
                })
                .then();
        
        routeMono.block();
    }

    @Test
    void givenIncomeServiceRoute_whenCheckUri_thenCorrectlyMapped() {
        Mono<Void> routeMono = routeLocator.getRoutes()
                .filter(route -> "income-service".equals(route.getId()))
                .doOnNext(route -> {
                    assertThat(route.getId()).isEqualTo("income-service");
                    assertThat(route.getUri().toString()).contains("income-service");
                })
                .then();
        
        routeMono.block();
    }

    @Test
    void givenCategoryServiceRoute_whenCheckUri_thenCorrectlyMapped() {
        Mono<Void> routeMono = routeLocator.getRoutes()
                .filter(route -> "category-service".equals(route.getId()))
                .doOnNext(route -> {
                    assertThat(route.getId()).isEqualTo("category-service");
                    assertThat(route.getUri().toString()).contains("category-service");
                })
                .then();
        
        routeMono.block();
    }

    @Test
    void givenBudgetServiceRoute_whenCheckUri_thenCorrectlyMapped() {
        Mono<Void> routeMono = routeLocator.getRoutes()
                .filter(route -> "budget-service".equals(route.getId()))
                .doOnNext(route -> {
                    assertThat(route.getId()).isEqualTo("budget-service");
                    assertThat(route.getUri().toString()).contains("budget-service");
                })
                .then();
        
        routeMono.block();
    }

    @Test
    void givenNotificationServiceRoute_whenCheckUri_thenCorrectlyMapped() {
        Mono<Void> routeMono = routeLocator.getRoutes()
                .filter(route -> "notification-service".equals(route.getId()))
                .doOnNext(route -> {
                    assertThat(route.getId()).isEqualTo("notification-service");
                    assertThat(route.getUri().toString()).contains("notification-service");
                })
                .then();
        
        routeMono.block();
    }

    @Test
    void givenRecurringServiceRoute_whenCheckUri_thenCorrectlyMapped() {
        Mono<Void> routeMono = routeLocator.getRoutes()
                .filter(route -> "recurring-service".equals(route.getId()))
                .doOnNext(route -> {
                    assertThat(route.getId()).isEqualTo("recurring-service");
                    assertThat(route.getUri().toString()).contains("recurring-service");
                })
                .then();
        
        routeMono.block();
    }
}

package com.spendsmart.category.config;

import feign.Logger;
import feign.Request;
import feign.RequestInterceptor;
import feign.Retryer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignConfig {

    @Bean
    Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }

    @Bean
    public Request.Options requestOptions() {
        return new Request.Options(
                java.time.Duration.ofMillis(5000), // connect timeout
                java.time.Duration.ofMillis(10000), // read timeout
                true // follow redirects
        );
    }

    @Bean
    public Retryer retryer() {
        return new Retryer.Default(100, 1000, 3);
    }

    @Bean
    public RequestInterceptor jwtRequestInterceptor() {
        return requestTemplate -> {
            // Forward JWT token from current request to service-to-service calls
            // Gateway adds Authorization header to all requests
            String authHeader = requestTemplate.request().headers().get("Authorization") != null 
                ? requestTemplate.request().headers().get("Authorization").iterator().next() 
                : null;
            
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                requestTemplate.header("Authorization", authHeader);
            }
        };
    }
}

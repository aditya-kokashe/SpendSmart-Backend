package com.spendsmart.auth.config;

import feign.Logger;
import feign.Request;
import feign.RequestInterceptor;
import feign.Retryer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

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
        return requestTemplate -> {                                          //Gets current HTTP request context ; then Convert To Servlet Attributes
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            
            if (attributes != null) {   //sometimes no HTTP request exists ; async thread, background jobs

                //Get Current Request
                HttpServletRequest request = attributes.getRequest();
                
                //Extract Authorization Header
                String authHeader = request.getHeader("Authorization");
                
                //Validate Header
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    
                    //FORWARD JWT
                    requestTemplate.header("Authorization", authHeader);
                }
            }
        };
    }
}


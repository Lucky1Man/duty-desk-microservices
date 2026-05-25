package com.dutydesk.duty.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VariablesConfig {

    @Value("${application.security.jwt.secret-key}")
    private String jwtKey;

    @Bean
    public String jwtKey() {
        return jwtKey;
    }
}

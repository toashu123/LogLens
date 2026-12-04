package com.loglens.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            // Disable CSRF for our stateless API testing.
            .csrf(csrf -> csrf.disable())
            // Enable HTTP Basic Authentication.
            .httpBasic(Customizer.withDefaults())
            // Configure which API endpoints are publicly accessible.
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/health",
                    "/actuator/health"
                ).permitAll()
                // Require authentication for all other endpoints.
                .anyRequest().authenticated()
            );

        return http.build();
    }
}

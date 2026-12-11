
package com.loglens.config;

import com.loglens.security.ApiKeyAuthenticationFilter;
import com.loglens.service.ApiKeyService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

    // First security chain: protect log APIs using API-key authentication.
    @Bean
    @Order(1)
    public SecurityFilterChain apiKeySecurityFilterChain(
            HttpSecurity http,
            ApiKeyService apiKeyService) throws Exception {

        http
            // Apply this chain only to log-related endpoints.
            .securityMatcher("/api/logs/**")

            .csrf(csrf -> csrf.disable())

            // API requests are authenticated independently without HTTP sessions.
            .sessionManagement(session ->
                    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // Return 401 when the request has no valid authentication.
            .exceptionHandling(exception ->
                    exception.authenticationEntryPoint(
                            new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

            // Register our custom API-key authentication filter.
            .addFilterBefore(
                    new ApiKeyAuthenticationFilter(apiKeyService),
                    UsernamePasswordAuthenticationFilter.class
            )

            // Every log endpoint requires an authenticated project.
            .authorizeHttpRequests(auth -> auth
                    .anyRequest().authenticated()
            );

        return http.build();
    }

    // Second security chain: retain HTTP Basic for administrative endpoints.
    @Bean
    @Order(2)
    public SecurityFilterChain basicAuthSecurityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .httpBasic(Customizer.withDefaults())

            .authorizeHttpRequests(auth -> auth
                // Keep health endpoints publicly accessible.
                .requestMatchers(
                        "/api/v1/health",
                        "/actuator/health"
                ).permitAll()

                // All other endpoints require HTTP Basic authentication.
                .anyRequest().authenticated()
            );

        return http.build();
    }
}

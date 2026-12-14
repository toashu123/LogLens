
package com.loglens.security;

import com.loglens.service.ApiKeyService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {  //OncePerRequestFilter allows us to execute custom logic before the request reaches our controller.

    private final ApiKeyService apiKeyService;

    public ApiKeyAuthenticationFilter(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        // Read the API key supplied by the client in the HTTP header.
        String rawApiKey = request.getHeader("X-API-Key");

        // If the header is missing, continue without authentication.
        // Spring Security will reject the request if authentication is required.
        if (rawApiKey == null || rawApiKey.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Validate the API key and retrieve its trusted project ID.
            String projectId = apiKeyService.authenticateApiKey(rawApiKey);

            // Create an authenticated Spring Security identity for this project.
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            projectId, //Principle, 	projectId returned by ApiKeyService.authenticateApiKey()
                            null, //Credentials,  	Set automatically by the three-argument UsernamePasswordAuthenticationToken constructor 
                            List.of(new SimpleGrantedAuthority("ROLE_PROJECT")) //Authority
                    );

            // Attach request details to the authentication object.
            authentication.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
            );

            // Store the authenticated project identity for this request.
            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

            // Continue processing the request.
            filterChain.doFilter(request, response);

        } catch (BadCredentialsException exception) {

            // Remove any authentication if the supplied API key is invalid.
            SecurityContextHolder.clearContext();

            // Return HTTP 401 Unauthorized.
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid API key"
            );
        }
    }
}

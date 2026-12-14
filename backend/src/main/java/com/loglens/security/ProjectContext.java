package com.loglens.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Provides access to the project identity authenticated by API-key security.
 * Whenever a service needs to know which project is making the request, 
 * it can call ProjectContext.getCurrentProjectId() instead of asking the client to provide a project ID.
 */
public final class ProjectContext { //why final? it prevents the other classes from extending ProjectContext as we do not want other implementation of this utility class.

    // Utility class: prevent object creation.
    private ProjectContext() {
    }

    /**
     * Returns the project ID associated with the authenticated API key.
     */
    public static String getCurrentProjectId() {

        // Retrieve the authentication information for the current request.
        Authentication authentication = SecurityContextHolder.getContext() //Spring Security uses SecurityContextHolder class to access the security context associated with the current execution.
                .getAuthentication();

        // Reject requests without an authenticated identity.
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new AuthenticationCredentialsNotFoundException(
                    "No authenticated project found");
        }

        // Ensure this identity belongs to a project authenticated through an API key.
        if (!authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_PROJECT"))) {

            throw new AccessDeniedException(
                    "Authenticated identity is not a project");
        }

        // Our ApiKeyAuthenticationFilter stores projectId as the principal.
        Object principal = authentication.getPrincipal();

        if (!(principal instanceof String projectId) //this checks whether the principle is a String. If it is, Java also creates the variable projectId containing that String. This syntax is called pattern matching for instanceof in modern Java.
                || projectId.isBlank()) {

            throw new AccessDeniedException(
                    "Invalid authenticated project identity");
        }

        return projectId;
    }
}
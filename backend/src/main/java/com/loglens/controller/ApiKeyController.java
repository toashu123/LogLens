
package com.loglens.controller;

import com.loglens.dto.request.ApiKeyCreateRequest;
import com.loglens.dto.response.ApiKeyCreateResponse;
import com.loglens.service.ApiKeyService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    public ApiKeyController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    // Create an API key for a specific project.
    @PostMapping("/{projectId}/api-keys")
    public ResponseEntity<ApiKeyCreateResponse> createApiKey(
            @PathVariable String projectId,
            @Valid @RequestBody ApiKeyCreateRequest request) {

        ApiKeyCreateResponse response = apiKeyService.createApiKey(
                projectId,
                request.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}

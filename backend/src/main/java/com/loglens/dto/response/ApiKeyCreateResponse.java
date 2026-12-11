
package com.loglens.dto.response;

import java.time.Instant;

public class ApiKeyCreateResponse {

    private String id;
    private String projectId;
    private String name;

    // The original API key is returned only once during creation.
    private String apiKey;

    private Instant createdAt;

    public ApiKeyCreateResponse(
            String id,
            String projectId,
            String name,
            String apiKey,
            Instant createdAt) {
        this.id = id;
        this.projectId = projectId;
        this.name = name;
        this.apiKey = apiKey;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getName() {
        return name;
    }

    public String getApiKey() {
        return apiKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

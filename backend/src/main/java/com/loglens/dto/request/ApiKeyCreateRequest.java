
package com.loglens.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ApiKeyCreateRequest {

    // A descriptive name, such as "Production Key" or "Development Key".
    @NotBlank(message = "API key name is required")
    @Size(max = 100, message = "API key name cannot exceed 100 characters")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}

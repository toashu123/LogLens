// Its responsibilities
// 1. Receive requests: Accepts project creation requests from Postman or the frontend.
// 2. Validate input: Uses @Valid to validate the request DTO.
// 3. Call service: Passes the project name to ProjectService.
// 4. Return HTTP response: Sends the created project and appropriate status code (201 Created) back to the client.

package com.loglens.controller;

import com.loglens.dto.request.ProjectCreateRequest;
import com.loglens.model.Project;
import com.loglens.service.ProjectService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    // Constructor injection.
    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    // Registers a new project.
    @PostMapping
    public ResponseEntity<Project> createProject(
            @Valid @RequestBody ProjectCreateRequest request) {

        log.info("Received project creation request: name={}", request.getName());

        Project project = projectService.createProject(request.getName());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(project);
    }
}
package com.loglens.service;

import com.loglens.model.Project;
import com.loglens.repository.ProjectRepository;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    // Constructor injection.
    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    // Registers a new project in LogLens.
    public Project createProject(String name) {

        Project project = new Project();

        // Generate a unique project ID.
        project.setProjectId("project-" + UUID.randomUUID());

        project.setName(name);
        project.setCreatedAt(Instant.now());

        Project savedProject = projectRepository.save(project);

        log.info(
                "Project created successfully: projectId={}, name={}",
                savedProject.getProjectId(),
                savedProject.getName()
        );

        return savedProject;
    }
}
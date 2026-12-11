
package com.loglens.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "projects")
public class Project {

    // Unique identifier for this project.
    @Id
    private String projectId;

    // Human-readable project name.
    private String name;

    // Time when the project was created.
    private Instant createdAt;

    public Project() {
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
// What will MongoDB store?
// For example, when a project is registered:
// {
//   "_id": "project-001",
//   "name": "Payment Application",
//   "createdAt": "2026-12-11T10:00:00Z"
// }


// We'll eventually generate unique project IDs rather than asking users to choose them.
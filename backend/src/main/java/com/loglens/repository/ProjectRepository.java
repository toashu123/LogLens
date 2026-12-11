// What does this do?
// By extending MongoRepository, Spring Data MongoDB automatically provides methods such as:
// Method	        Purpose
// save(project)	Save a project
// findById(id)	    Find a project by ID
// findAll()	    Retrieve all projects
// deleteById(id)	Delete a project
// existsById(id)	Check whether a project exists

// We don't need to write MongoDB queries manually for these basic operations.

package com.loglens.repository;

import com.loglens.model.Project;
import org.springframework.data.mongodb.repository.MongoRepository;

// Provides MongoDB CRUD operations for Project documents.
public interface ProjectRepository extends MongoRepository<Project, String> {
}
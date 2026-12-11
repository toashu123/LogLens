
package com.loglens.repository;

import com.loglens.model.ApiKey;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

import javax.swing.Spring;

public interface ApiKeyRepository extends MongoRepository<ApiKey, String> {

    // Find an API key using its SHA-256 hash.
    // Optional represents a result that may or may not exist.
    Optional<ApiKey> findByKeyHash(String keyHash); //1. Backend hashes the recieves key. 2. Searches MongoDb using that hash. 3. Retrives the associated project.

     // Spring Data supports query generation through method naming conventions.
    // Check whether a project already has an active API key.
    boolean existsByProjectIdAndRevokedFalse(String projectId); //Checks whether the project already has an active API key. We'll use this to enforce our initial one-active-key-per-project rule.
}

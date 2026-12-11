
package com.loglens.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "api_keys")
public class ApiKey {

    @Id
    private String id;

    // Project that owns this API key.
    private String projectId;

    // Store the SHA-256 hash, never the original API key.
    @Indexed(unique = true)
    private String keyHash;

    // Human-readable name to identify the key.
    private String name;

    // When the API key was created.
    private Instant createdAt;

    // Optional expiry time. Null means no expiry.
    private Instant expiresAt;

    // Allows us to revoke a key without deleting it.
    private boolean revoked;

    // Tracks the last time this key was successfully used.
    private Instant lastUsedAt;

    public ApiKey() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProjectId() {  //Identifies the owning project
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public String getKeyHash() {  //Stores the hashed API Key
        return keyHash;
    }

    public void setKeyHash(String keyHash) {
        this.keyHash = keyHash;
    }

    public String getName() {  //Identifies the key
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

    public Instant getExpiresAt() { //Controls key expiration
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) { 
        this.expiresAt = expiresAt;
    }

    public boolean isRevoked() { //Disable a compromised or unwanted key
        return revoked;
    }

    public void setRevoked(boolean revoked) {
        this.revoked = revoked;
    }

    public Instant getLastUsedAt() {  //Tracks API-key usage
        return lastUsedAt;
    }

    public void setLastUsedAt(Instant lastUsedAt) {
        this.lastUsedAt = lastUsedAt;
    }
}

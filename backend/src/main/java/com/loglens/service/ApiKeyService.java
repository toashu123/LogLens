package com.loglens.service;

import com.loglens.dto.response.ApiKeyCreateResponse;
import com.loglens.model.ApiKey;
import com.loglens.repository.ApiKeyRepository;
import com.loglens.repository.ProjectRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.authentication.BadCredentialsException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
public class ApiKeyService {

    private final ApiKeyRepository apiKeyRepository;
    private final ProjectRepository projectRepository;

    // SecureRandom generates unpredictable API key values.
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public ApiKeyService(
            ApiKeyRepository apiKeyRepository,
            ProjectRepository projectRepository) {
        this.apiKeyRepository = apiKeyRepository;
        this.projectRepository = projectRepository;
    }

    public ApiKeyCreateResponse createApiKey(String projectId, String name) {

        // Verify that the requested project exists.
        if (!projectRepository.existsById(projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Project not found");
        }

        // Enforce the initial rule: one active API key per project.
        if (apiKeyRepository.existsByProjectIdAndRevokedFalse(projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This project already has an active API key");
        }

        // Generate the original API key. It will never be stored in MongoDB.
        String rawApiKey = generateApiKey();

        // Store only the SHA-256 hash of the original key.
        String keyHash = hashApiKey(rawApiKey);

        Instant createdAt = Instant.now();

        ApiKey apiKey = new ApiKey();
        apiKey.setProjectId(projectId);
        apiKey.setName(name);
        apiKey.setKeyHash(keyHash);
        apiKey.setCreatedAt(createdAt);
        apiKey.setExpiresAt(null);
        apiKey.setRevoked(false);

        // Persist the hashed key and its metadata.
        ApiKey savedApiKey = apiKeyRepository.save(apiKey);

        // Never log the original API key.
        log.info("API key created for projectId={}, keyId={}",
                projectId, savedApiKey.getId());

        // Return the original key only in this creation response.
        return new ApiKeyCreateResponse(
                savedApiKey.getId(),
                savedApiKey.getProjectId(),
                savedApiKey.getName(),
                rawApiKey,
                savedApiKey.getCreatedAt()
        );
    }

    private String generateApiKey() {

        // Generate 32 cryptographically secure random bytes.
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);

        // URL-safe encoding avoids problematic characters in HTTP headers.
        String encodedKey = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        return "ll_" + encodedKey;
    }

    private String hashApiKey(String rawApiKey) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(
                    rawApiKey.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hashBytes);

        } catch (NoSuchAlgorithmException exception) {
            // SHA-256 is required by Java, so this indicates a runtime problem.
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable", exception);
        }
    }

    public String authenticateApiKey(String rawApiKey) {

        // Reject missing or blank API keys.
        if (rawApiKey == null || rawApiKey.isBlank()) {
            throw new BadCredentialsException("Invalid API key");
        }

        // Hash the received key before looking it up in MongoDB.
        String keyHash = hashApiKey(rawApiKey);

        ApiKey apiKey = apiKeyRepository.findByKeyHash(keyHash)
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid API key"));

        // Reject keys that have been revoked.
        if (apiKey.isRevoked()) {
            throw new BadCredentialsException("Invalid API key");
        }

        // Reject keys that have expired.
        Instant now = Instant.now();

        if (apiKey.getExpiresAt() != null
                && !apiKey.getExpiresAt().isAfter(now)) {
            throw new BadCredentialsException("Invalid API key");
        }

        // Track when this API key was last successfully used.
        apiKey.setLastUsedAt(now);
        apiKeyRepository.save(apiKey);

        log.info("API key authenticated successfully for projectId={}",
                apiKey.getProjectId());

        // Return the trusted project ID from the database.
        return apiKey.getProjectId();
    }

}

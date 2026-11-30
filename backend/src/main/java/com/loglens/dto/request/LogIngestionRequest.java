// We don't want external clients to directly control our MongoDB document.

package com.loglens.dto.request;

import com.loglens.model.LogLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public class LogIngestionRequest {

    @NotNull(message = "Timestamp is required")
    private Instant timestamp;

    @NotNull(message = "Log level is required")
    private LogLevel level;

    @NotBlank(message = "Service name is required")
    @Size(max = 100, message = "Service name cannot exceed 100 characters")
    private String service;

    @Size(max = 255, message = "Logger name cannot exceed 255 characters")
    private String logger;

    @NotBlank(message = "Log message is required")
    @Size(max = 10000, message = "Log message cannot exceed 10000 characters")
    private String message;

    private String exceptionType;

    private String stackTrace;

    public LogIngestionRequest() {
    }

    // Getters and Setters

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public LogLevel getLevel() {
        return level;
    }

    public void setLevel(LogLevel level) {
        this.level = level;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public String getLogger() {
        return logger;
    }

    public void setLogger(String logger) {
        this.logger = logger;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getExceptionType() {
        return exceptionType;
    }

    public void setExceptionType(String exceptionType) {
        this.exceptionType = exceptionType;
    }

    public String getStackTrace() {
        return stackTrace;
    }

    public void setStackTrace(String stackTrace) {
        this.stackTrace = stackTrace;
    }
}

// Flow - 
// Client
//   |
//   v
// LogIngestionRequest
//   |
//   v
// Validation
//   |
//   v
// LogIngestionService
//   |
//   v
// LogEvent
//   |
//   v
// LogEventRepository
//   |
//   v
// MongoDB

package com.loglens.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "logs")   //Maps this Java class to the MongoDB logs collection.
public class LogEvent {

    @Id    //Identifies the unique MongoDB document ID.
    private String id;

    private Instant timestamp;  //Represents a timestamp in UTC.

    private LogLevel level;   //Restricts severity to our defined enum values.

    private String service;

    private String logger;

    private String message;

    private String exceptionType; //Store exception information when available.

    private String stackTrace;  //Store exception information when available.

    // Identifies the project to which this log belongs.
    private String projectId;

    public LogEvent() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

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
    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }
}


// sample document:
// {
//   "_id": "generated-id",
//   "timestamp": "2026-11-30T09:30:00Z",
//   "level": "ERROR",
//   "service": "payment-service",
//   "logger": "PaymentProcessor",
//   "message": "Payment processing failed",
//   "exceptionType": "PaymentException",
//   "stackTrace": "..."
// }
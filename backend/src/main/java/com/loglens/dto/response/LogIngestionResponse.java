
package com.loglens.dto.response;

import java.time.Instant;

public class LogIngestionResponse {

    private String id;

    private String status;

    private String message;

    private Instant timestamp;

    public LogIngestionResponse() {
    }

    public LogIngestionResponse(
            String id,
            String status,
            String message,
            Instant timestamp) {
        this.id = id;
        this.status = status;
        this.message = message;
        this.timestamp = timestamp;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}

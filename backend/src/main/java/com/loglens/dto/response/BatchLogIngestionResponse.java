package com.loglens.dto.response;

public class BatchLogIngestionResponse {

    private String status;
    private String message;
    private int acceptedCount;

    public BatchLogIngestionResponse() {
    }

    public BatchLogIngestionResponse(
            String status,
            String message,
            int acceptedCount) {

        this.status = status;
        this.message = message;
        this.acceptedCount = acceptedCount;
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

    public int getAcceptedCount() {
        return acceptedCount;
    }

    public void setAcceptedCount(int acceptedCount) {
        this.acceptedCount = acceptedCount;
    }
}
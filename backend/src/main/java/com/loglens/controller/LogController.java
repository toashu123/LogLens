
package com.loglens.controller;

import com.loglens.dto.request.LogIngestionRequest;
import com.loglens.dto.response.LogIngestionResponse;
import com.loglens.model.LogEvent;
import com.loglens.service.LogIngestionService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller responsible for receiving and retrieving log events.
 */
@RestController
@RequestMapping("/api/logs")
public class LogController {

    // Service layer handles log ingestion and retrieval operations.
    private final LogIngestionService logIngestionService;

    // Constructor injection: Spring provides the service instance.
    public LogController(LogIngestionService logIngestionService) {
        this.logIngestionService = logIngestionService;
    }

    /**
     * API endpoint to ingest a new log event.
     *
     * @param request incoming log data
     * @return response containing the saved log details
     */
    @PostMapping
    public ResponseEntity<LogIngestionResponse> ingestLog(
            @Valid @RequestBody LogIngestionRequest request) {

        // Pass the request to the service layer.
        LogIngestionResponse response = logIngestionService.ingestLog(request);

        // Return HTTP 201 (Created) after successful ingestion.
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * API endpoint to retrieve logs using pagination.
     *
     * @param page page number, starting from 0
     * @param size number of logs to retrieve per page
     * @return paginated log events with metadata
     */
    @GetMapping
    public ResponseEntity<Page<LogEvent>> getAllLogs(

            // Accept page number from the URL; default to the first page.
            @RequestParam(defaultValue = "0") int page,

            // Accept page size from the URL; default to 10 logs.
            @RequestParam(defaultValue = "10") int size) {

        // Retrieve the requested page of logs through the service layer.
        Page<LogEvent> logs = logIngestionService.getAllLogs(page, size);

        // Return HTTP 200 (OK) with logs and pagination metadata.
        return ResponseEntity.ok(logs);
    }
}

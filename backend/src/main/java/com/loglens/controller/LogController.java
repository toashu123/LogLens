
package com.loglens.controller;

import com.loglens.dto.request.LogIngestionRequest;
import com.loglens.dto.response.LogCursorResponse;
import com.loglens.dto.response.LogIngestionResponse;
import com.loglens.service.LogIngestionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/logs")
public class LogController {

    private final LogIngestionService logIngestionService;

    public LogController(LogIngestionService logIngestionService) {
        this.logIngestionService = logIngestionService;
    }

    @PostMapping
    public ResponseEntity<LogIngestionResponse> ingestLog(
            @Valid @RequestBody LogIngestionRequest request) {

        LogIngestionResponse response =
                logIngestionService.ingestLog(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<LogCursorResponse> getLogs(
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String cursor) {

        LogCursorResponse response =
                logIngestionService.getLogs(limit, cursor);

        return ResponseEntity.ok(response);
    }
}

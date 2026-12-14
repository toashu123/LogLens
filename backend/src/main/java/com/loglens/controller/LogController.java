
package com.loglens.controller;

import com.loglens.dto.request.LogIngestionRequest;
import com.loglens.dto.response.LogCursorResponse;
import com.loglens.dto.response.LogIngestionResponse;
import com.loglens.service.LogIngestionService;
import com.loglens.dto.response.BatchLogIngestionResponse;

import jakarta.validation.Valid;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.extern.slf4j.Slf4j;

@Slf4j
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

    // Retrieves logs with optional filters and cursor pagination
    @GetMapping
    public ResponseEntity<LogCursorResponse> getLogs(
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String levels,
            @RequestParam(required = false) String service,
            @RequestParam(required = false) String loggerName,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String message,
            @RequestParam(required = false) String exceptionType,
            @RequestParam(required = false) String stackTrace) {
        
            log.info(
                    "Received log search request: limit={}, level={}, service={}, logger={}, exceptionType={},stackTrace={}",
                    limit, level, service, loggerName, startTime, endTime, exceptionType,stackTrace
            );

        LogCursorResponse response =
                logIngestionService.getLogs(limit, cursor,level,levels,service,loggerName,startTime,endTime,message,exceptionType,stackTrace);

        return ResponseEntity.ok(response);
    }

        // Accepts and ingests multiple log events in one request.
        @PostMapping("/batch")
        public ResponseEntity<BatchLogIngestionResponse> ingestLogsBatch(
                @RequestBody List<@Valid LogIngestionRequest> requests) {

        BatchLogIngestionResponse response =
                logIngestionService.ingestLogsBatch(requests);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
        }
}

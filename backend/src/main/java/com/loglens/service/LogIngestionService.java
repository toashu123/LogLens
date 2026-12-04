
package com.loglens.service;

import com.loglens.dto.request.LogIngestionRequest;
import com.loglens.dto.response.LogIngestionResponse;
import com.loglens.model.LogEvent;
import com.loglens.repository.LogEventRepository;

import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Service responsible for handling log ingestion and retrieval operations.
 */
@Service
public class LogIngestionService {

    // Repository used to perform database operations on log events.
    private final LogEventRepository logEventRepository;

    // Constructor injection: Spring provides the LogEventRepository instance.
    public LogIngestionService(LogEventRepository logEventRepository) {
        this.logEventRepository = logEventRepository;
    }

    /**
     * Converts the incoming request into a LogEvent,
     * saves it in MongoDB, and returns the ingestion response.
     *
     * @param request incoming log data from the API
     * @return response containing the saved log details
     */
    public LogIngestionResponse ingestLog(LogIngestionRequest request) {

        // Convert the request DTO into a MongoDB model.
        LogEvent logEvent = new LogEvent();

        logEvent.setTimestamp(request.getTimestamp());
        logEvent.setLevel(request.getLevel());
        logEvent.setService(request.getService());
        logEvent.setLogger(request.getLogger());
        logEvent.setMessage(request.getMessage());
        logEvent.setExceptionType(request.getExceptionType());
        logEvent.setStackTrace(request.getStackTrace());

        // Save the log event into MongoDB.
        LogEvent savedLog = logEventRepository.save(logEvent);

        // Create and return the API response.
        return new LogIngestionResponse(
                savedLog.getId(),
                "SUCCESS",
                "Log ingested successfully",
                savedLog.getTimestamp()
        );
    }

    /**
     * Retrieves all stored log events from MongoDB.
     *
     * @return list of all log events
     */
    public Page<LogEvent> getAllLogs(int page, int size) {

        // Sort logs by timestamp in descending order (newest first).
        Pageable pageable = PageRequest.of(page,size, Sort.by(Sort.Direction.DESC, "timestamp"));

        // Fetch only the requested page from MongoDB.
        return logEventRepository.findAll(pageable);
    }
}

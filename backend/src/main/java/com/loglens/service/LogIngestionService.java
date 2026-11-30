
package com.loglens.service;

import com.loglens.dto.request.LogIngestionRequest;
import com.loglens.dto.response.LogIngestionResponse;
import com.loglens.model.LogEvent;
import com.loglens.repository.LogEventRepository;
import org.springframework.stereotype.Service;

@Service
public class LogIngestionService {

    private final LogEventRepository logEventRepository;

    public LogIngestionService(LogEventRepository logEventRepository) {
        this.logEventRepository = logEventRepository;
    }

    public LogIngestionResponse ingestLog(LogIngestionRequest request) {

        // Convert request DTO into MongoDB model
        LogEvent logEvent = new LogEvent();

        logEvent.setTimestamp(request.getTimestamp());
        logEvent.setLevel(request.getLevel());
        logEvent.setService(request.getService());
        logEvent.setLogger(request.getLogger());
        logEvent.setMessage(request.getMessage());
        logEvent.setExceptionType(request.getExceptionType());
        logEvent.setStackTrace(request.getStackTrace());

        // Save log into MongoDB
        LogEvent savedLog = logEventRepository.save(logEvent);

        // Create API response
        return new LogIngestionResponse(
                savedLog.getId(),
                "SUCCESS",
                "Log ingested successfully",
                savedLog.getTimestamp()
        );
    }
}

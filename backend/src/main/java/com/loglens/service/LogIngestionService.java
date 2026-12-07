
package com.loglens.service;

import com.loglens.dto.request.LogIngestionRequest;
import com.loglens.dto.response.LogIngestionResponse;
import com.loglens.dto.response.LogCursorResponse;
import com.loglens.model.LogEvent;
import com.loglens.repository.LogEventRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service
public class LogIngestionService {

    private static final Logger log =
            LoggerFactory.getLogger(LogIngestionService.class);

    private final LogEventRepository logEventRepository;
    private final MongoTemplate mongoTemplate;

    // Constructor injection
    public LogIngestionService(
            LogEventRepository logEventRepository,
            MongoTemplate mongoTemplate) {

        this.logEventRepository = logEventRepository;
        this.mongoTemplate = mongoTemplate;
    }

    // Saves an incoming log event into MongoDB
    public LogIngestionResponse ingestLog(LogIngestionRequest request) {

        LogEvent logEvent = new LogEvent();

        logEvent.setTimestamp(request.getTimestamp());
        logEvent.setLevel(request.getLevel());
        logEvent.setService(request.getService());
        logEvent.setLogger(request.getLogger());
        logEvent.setMessage(request.getMessage());
        logEvent.setExceptionType(request.getExceptionType());
        logEvent.setStackTrace(request.getStackTrace());

        LogEvent savedLog = logEventRepository.save(logEvent);

        log.info(
                "Log ingested successfully: id={}, service={}, level={}",
                savedLog.getId(),
                savedLog.getService(),
                savedLog.getLevel()
        );

        return new LogIngestionResponse(
                savedLog.getId(),
                "SUCCESS",
                "Log ingested successfully",
                savedLog.getTimestamp()
        );
    }

    // Retrieves logs using cursor-based pagination
    public LogCursorResponse getLogs(int limit, String cursor) {

        // Validate the requested batch size
        if (limit < 1 || limit > 100) {
            log.warn("Invalid log retrieval limit: {}", limit);
            throw new IllegalArgumentException(
                    "Limit must be between 1 and 100"
            );
        }

        Query query;

        // First request: no cursor is provided
        if (cursor == null || cursor.isBlank()) {
            query = new Query();
        } else {

            // Decode cursor to get the last timestamp and ID
            LogCursor decodedCursor = decodeCursor(cursor);

            // Fetch records after the cursor in descending order
            Criteria cursorCriteria = new Criteria().orOperator(
                    Criteria.where("timestamp")
                            .lt(decodedCursor.timestamp()),

                    new Criteria().andOperator(
                            Criteria.where("timestamp")
                                    .is(decodedCursor.timestamp()),

                            Criteria.where("id")
                                    .lt(decodedCursor.id())
                    )
            );

            query = new Query(cursorCriteria);
        }

        // Sort by timestamp and ID in descending order
        Sort sort = Sort.by(
                Sort.Order.desc("timestamp"),
                Sort.Order.desc("id")
        );

        query.with(sort);

        // Fetch one additional record to determine whether more exist
        query.limit(limit + 1);

        List<LogEvent> results =
                mongoTemplate.find(query, LogEvent.class);

        // Check whether another page is available
        boolean hasMore = results.size() > limit;

        // Remove the extra record
        if (hasMore) {
            results.remove(results.size() - 1);
        }

        // Generate the next cursor
        String nextCursor = null;

        if (hasMore && !results.isEmpty()) {

            LogEvent lastLog = results.get(results.size() - 1);

            nextCursor = encodeCursor(
                    lastLog.getTimestamp(),
                    lastLog.getId()
            );
        }

        log.info(
                "Logs retrieved successfully: limit={}, returned={}, hasMore={}",
                limit,
                results.size(),
                hasMore
        );

        return new LogCursorResponse(
                results,
                nextCursor,
                hasMore
        );
    }

    // Converts timestamp and ID into a Base64 URL-safe cursor
    private String encodeCursor(Instant timestamp, String id) {

        String cursorData = timestamp.toString() + "\n" + id;

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        cursorData.getBytes(StandardCharsets.UTF_8)
                );
    }

    // Decodes and validates the cursor
    private LogCursor decodeCursor(String cursor) {

        try {
            String decoded = new String(
                    Base64.getUrlDecoder().decode(cursor),
                    StandardCharsets.UTF_8
            );

            String[] parts = decoded.split("\n", -1);

            if (parts.length != 2
                    || parts[0].isBlank()
                    || parts[1].isBlank()) {

                throw new IllegalArgumentException();
            }

            Instant timestamp = Instant.parse(parts[0]);
            String id = parts[1];

            return new LogCursor(timestamp, id);

        } catch (RuntimeException exception) {

            log.warn("Invalid pagination cursor received");

            throw new IllegalArgumentException(
                    "Invalid pagination cursor"
            );
        }
    }

    // Internal representation of the cursor position
    private record LogCursor(
            Instant timestamp,
            String id
    ) {
    }
}

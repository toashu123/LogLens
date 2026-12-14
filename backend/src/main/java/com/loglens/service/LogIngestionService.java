
package com.loglens.service;

import com.loglens.dto.request.LogIngestionRequest;
import com.loglens.dto.response.LogIngestionResponse;
import com.loglens.dto.response.BatchLogIngestionResponse;
import com.loglens.dto.response.LogCursorResponse;
import com.loglens.model.LogEvent;
import com.loglens.repository.LogEventRepository;
import com.loglens.security.ProjectContext;
import com.loglens.dto.response.BatchLogIngestionResponse;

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
import com.loglens.model.LogLevel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.time.DateTimeException;
import java.util.regex.Pattern;

@Slf4j
@Service
public class LogIngestionService {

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

                 // Get the project ID from the authenticated API key.
                String projectId = ProjectContext.getCurrentProjectId();


                LogEvent logEvent = new LogEvent();

                // Associate this log with its authenticated project.
                logEvent.setProjectId(projectId);
                logEvent.setTimestamp(request.getTimestamp());
                logEvent.setLevel(request.getLevel());
                logEvent.setService(request.getService());
                logEvent.setLogger(request.getLogger());
                logEvent.setMessage(request.getMessage());
                logEvent.setExceptionType(request.getExceptionType());
                logEvent.setStackTrace(request.getStackTrace());

                // Save the project-associated log.
                LogEvent savedLog = logEventRepository.save(logEvent);

                log.info(
                                "Log ingested successfully: id={}, service={}, level={}",
                                savedLog.getId(),
                                savedLog.getService(),
                                savedLog.getLevel());

                return new LogIngestionResponse(
                                savedLog.getId(),
                                "SUCCESS",
                                "Log ingested successfully",
                                savedLog.getTimestamp());
        }

        // Ingests multiple log events in a single MongoDB bulk insert.
        public BatchLogIngestionResponse ingestLogsBatch(
                List<LogIngestionRequest> requests) {

        // Enforce batch limits at the service layer as well.
        if (requests == null || requests.isEmpty()) {
                throw new IllegalArgumentException(
                        "Batch must contain at least one log");
        }

        if (requests.size() > 100) {
                throw new IllegalArgumentException(
                        "Batch cannot contain more than 100 logs");
        }

        // Get the project ID from the authenticated API key.
        String projectId = ProjectContext.getCurrentProjectId();

        List<LogEvent> logEvents = new ArrayList<>();

        // Convert every request DTO into a MongoDB document.
        for (LogIngestionRequest request : requests) {

                LogEvent logEvent = new LogEvent();

                // Assign the authenticated project to every log.
                logEvent.setProjectId(projectId);
                logEvent.setTimestamp(request.getTimestamp());
                logEvent.setLevel(request.getLevel());
                logEvent.setService(request.getService());
                logEvent.setLogger(request.getLogger());
                logEvent.setMessage(request.getMessage());
                logEvent.setExceptionType(request.getExceptionType());
                logEvent.setStackTrace(request.getStackTrace());

                logEvents.add(logEvent);
        }

        // Insert all documents together instead of saving individually.
        mongoTemplate.insert(logEvents, LogEvent.class);

        log.info(
                "Batch logs ingested successfully: projectId={}, acceptedCount={}",
                projectId,
                logEvents.size());

        return new BatchLogIngestionResponse(
                "SUCCESS",
                "Batch logs ingested successfully",
                logEvents.size());
        }

        // Retrieves logs using cursor-based pagination
        // Retrieves logs using dynamic filters and cursor-based pagination
        public LogCursorResponse getLogs(
                        int limit,
                        String cursor,
                        String level,
                        String levels,
                        String service,
                        String loggerName,
                        String startTime,
                        String endTime,
                        String message,
                        String exceptionType,
                        String stackTrace) {

                // Validate the requested batch size
                if (limit < 1 || limit > 100) {
                        log.warn("Invalid log retrieval limit: {}", limit);
                        throw new IllegalArgumentException(
                                        "Limit must be between 1 and 100");
                }

                // Store all search conditions
                List<Criteria> criteriaList = new ArrayList<>();

                // Get the project ID associated with the authenticated API key.
                String projectId = ProjectContext.getCurrentProjectId();

                // Restrict retrieval to logs belonging to this project.
                criteriaList.add(Criteria.where("projectId").is(projectId));

                log.info("Applying project-level log isolation for projectId={}", projectId);

                // Filter by log level
                // Multiple log-level filtering takes precedence when supplied.
                if (levels != null && !levels.isBlank()) {

                List<LogLevel> selectedLevels = Arrays.stream(levels.split(","))
                        .map(String::trim)
                        .filter(value -> !value.isEmpty())
                        .map(value -> {
                                try {
                                return LogLevel.valueOf(value.toUpperCase(Locale.ROOT));
                                } catch (IllegalArgumentException ex) {
                                throw new IllegalArgumentException(
                                        "Invalid log level: " + value
                                                + ". Allowed values: "
                                                + Arrays.toString(LogLevel.values())
                                );
                                }
                        })
                        .distinct()
                        .toList();

                if (selectedLevels.isEmpty()) {
                        throw new IllegalArgumentException(
                                "At least one valid log level must be provided."
                        );
                }

                criteriaList.add(
                        Criteria.where("level").in(selectedLevels)
                );

                log.info("Applying multiple log-level filter: {}", selectedLevels);

                } else if (level != null && !level.isBlank()) {

                // Preserve backward compatibility with the existing single-level parameter.
                try {
                        LogLevel selectedLevel =
                                LogLevel.valueOf(level.trim().toUpperCase(Locale.ROOT));

                        criteriaList.add(Criteria.where("level").is(selectedLevel));

                        log.info("Applying single log-level filter: {}", selectedLevel);

                } catch (IllegalArgumentException ex) {
                        throw new IllegalArgumentException(
                                "Invalid log level: " + level
                                        + ". Allowed values: "
                                        + Arrays.toString(LogLevel.values())
                        );
                }
                }

                // Filter by service name
                if (service != null && !service.isBlank()) {
                        criteriaList.add(
                                        Criteria.where("service").is(service.trim()));
                }

                // Apply the start-time filter (inclusive)
                Instant startInstant = null;

                if (startTime != null && !startTime.isBlank()) {
                        try {
                                // Parse the ISO-8601 timestamp into an Instant
                                startInstant = Instant.parse(startTime.trim());

                                criteriaList.add(
                                                Criteria.where("timestamp").gte(startInstant));

                                log.info("Applying start-time filter: {}", startInstant);

                        } catch (DateTimeException exception) {
                                log.warn("Invalid start-time received: {}", startTime);

                                throw new IllegalArgumentException(
                                                "Invalid startTime. Use ISO-8601 format, for example: 2026-12-07T09:00:00Z");
                        }
                }

                // Apply the end-time filter (inclusive)
                Instant endInstant = null; // these varibales are the temporary varibales and are used to contruct the
                                           // mongodb search query.

                if (endTime != null && !endTime.isBlank()) {
                        try {
                                // Parse the ISO-8601 timestamp into an Instant
                                endInstant = Instant.parse(endTime.trim());

                                criteriaList.add(
                                                Criteria.where("timestamp").lte(endInstant));

                                log.info("Applying end-time filter: {}", endInstant);

                        } catch (DateTimeException exception) {
                                log.warn("Invalid end-time received: {}", endTime);

                                throw new IllegalArgumentException(
                                                "Invalid endTime. Use ISO-8601 format, for example: 2026-12-07T14:00:00Z");
                        }
                }

                // Ensure the start time is not later than the end time
                if (startInstant != null && endInstant != null
                                && startInstant.isAfter(endInstant)) {

                        log.warn(
                                        "Invalid time range: startTime={} is after endTime={}",
                                        startInstant, endInstant);

                        throw new IllegalArgumentException(
                                        "startTime must be earlier than or equal to endTime");
                }
                // Apply cursor condition when retrieving subsequent pages
                if (cursor != null && !cursor.isBlank()) {

                        LogCursor decodedCursor = decodeCursor(cursor);

                        Criteria cursorCriteria = new Criteria().orOperator(
                                        Criteria.where("timestamp")
                                                        .lt(decodedCursor.timestamp()),

                                        new Criteria().andOperator(
                                                        Criteria.where("timestamp")
                                                                        .is(decodedCursor.timestamp()),

                                                        Criteria.where("id")
                                                                        .lt(decodedCursor.id())));

                        criteriaList.add(cursorCriteria);
                }

                // Filter by logger name
                if (loggerName != null && !loggerName.isBlank()) {
                        criteriaList.add(
                                        Criteria.where("logger").is(loggerName.trim()));
                }

                // Filter logs by message content (case-insensitive substring search)
                if (message != null && !message.isBlank()) {

                        // Escape special regex characters so user input is treated as plain text
                        String searchText = Pattern.quote(message.trim()); //Pattern.quote() is important because it treats special characters in the user's search input as literal text rather tham regex instructions.

                        criteriaList.add(
                                        Criteria.where("message")
                                                        .regex(searchText, "i")); //.add will search the mongodb for the Database anywhere in the message, without considering uppercase or lowercase

                        log.info("Applying message search filter: {}", message.trim());
                }

                // Exception type substring search (case-insensitive)
                if (exceptionType != null && !exceptionType.isBlank()) {

                // Treat the input as literal text rather than a regular expression.
                String searchText = Pattern.quote(exceptionType.trim());

                criteriaList.add(
                        Criteria.where("exceptionType").regex(searchText, "i")
                );

                log.info("Applying exception type filter: {}", exceptionType.trim());
                }

                // Stack trace substring search (case-insensitive)
                if (stackTrace != null && !stackTrace.isBlank()) {

                // Escape special regex characters so the input is treated as literal text.
                String searchText = Pattern.quote(stackTrace.trim());

                criteriaList.add(
                        Criteria.where("stackTrace").regex(searchText, "i")
                );

                log.info("Applying stack trace filter: {}", stackTrace.trim());
                }

                // Build the MongoDB query using all available conditions
                Query query;

                if (criteriaList.isEmpty()) {
                        query = new Query();
                } else {
                        query = new Query(
                                        new Criteria().andOperator(
                                                        criteriaList.toArray(new Criteria[0])));
                }

                // Sort by timestamp and ID in descending order
                Sort sort = Sort.by(
                                Sort.Order.desc("timestamp"),
                                Sort.Order.desc("id"));

                query.with(sort);

                // Fetch one additional record to check whether more results exist, If the
                // requested limit is 10, the service fetches up to 11 records.
                query.limit(limit + 1);

                List<LogEvent> results = mongoTemplate.find(query, LogEvent.class);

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
                                        lastLog.getId());
                }

                log.info(
                                "Logs retrieved: limit={}, level={}, service={}, logger={}, message={}, returned={}, hasMore={}", //this helps to know which filter applied during the search
                                limit,
                                level,
                                service,
                                loggerName,
                                message,
                                results.size(),
                                hasMore);

                return new LogCursorResponse(
                                results,
                                nextCursor,
                                hasMore);
        }

        // Converts timestamp and ID into a Base64 URL-safe cursor
        private String encodeCursor(Instant timestamp, String id) {

                String cursorData = timestamp.toString() + "\n" + id;

                return Base64.getUrlEncoder()
                                .withoutPadding()
                                .encodeToString(
                                                cursorData.getBytes(StandardCharsets.UTF_8));
        }

        // Decodes and validates the cursor
        private LogCursor decodeCursor(String cursor) {

                try {
                        String decoded = new String(
                                        Base64.getUrlDecoder().decode(cursor),
                                        StandardCharsets.UTF_8);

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
                                        "Invalid pagination cursor");
                }
        }

        // Internal representation of the cursor position
        private record LogCursor(
                        Instant timestamp,
                        String id) {
        }
}

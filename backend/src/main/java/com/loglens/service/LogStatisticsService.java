
package com.loglens.service;

import com.loglens.dto.response.LogSummaryResponse;
import com.loglens.dto.response.TopServiceResponse;
import com.loglens.model.LogLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.group;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;

import com.loglens.dto.response.LogTimelineBucket;
import com.loglens.dto.response.LogTimelineResponse;

import org.bson.Document;

import java.time.Duration;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
/**
 * Handles log statistics and analytics operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LogStatisticsService {

    private final MongoTemplate mongoTemplate;

    /**
     * Calculates log counts grouped by severity.
     */
    public LogSummaryResponse getSummary(Instant startTime, Instant endTime) {

        log.info("Generating log summary statistics. startTime={}, endTime={}",
                startTime, endTime);

        // Initialize every supported log level with zero.
        Map<LogLevel, Long> levelCounts = new EnumMap<>(LogLevel.class);

        for (LogLevel level : LogLevel.values()) {
            levelCounts.put(level, 0L);
        }

        // Build optional timestamp filters.
        Criteria criteria = new Criteria();

        if (startTime != null && endTime != null) {
            criteria.and("timestamp").gte(startTime).lte(endTime);
        } else if (startTime != null) {
            criteria.and("timestamp").gte(startTime);
        } else if (endTime != null) {
            criteria.and("timestamp").lte(endTime);
        }

        // Create the MongoDB aggregation pipeline.
        Aggregation aggregation;

        if (startTime != null || endTime != null) {
            aggregation = Aggregation.newAggregation(
                    match(criteria),
                    group("level").count().as("count")
            );
        } else {
            aggregation = Aggregation.newAggregation(
                    group("level").count().as("count")
            );
        }

        // Execute aggregation directly in MongoDB.
        AggregationResults<LevelCountResult> results =
                mongoTemplate.aggregate(
                        aggregation,
                        "logs",
                        LevelCountResult.class
                );

        long totalLogs = 0L;
        long errorCount = 0L;

        // Process the grouped results returned by MongoDB.
        for (LevelCountResult result : results.getMappedResults()) {

            if (result.getId() == null) {
                continue;
            }

            try {
                LogLevel level = LogLevel.valueOf(result.getId());

                levelCounts.put(level, result.getCount());
                totalLogs += result.getCount();

                if (level == LogLevel.ERROR || level == LogLevel.FATAL) {
                    errorCount += result.getCount();
                }

            } catch (IllegalArgumentException exception) {
                log.warn("Ignoring unknown log level: {}", result.getId());
            }
        }

        // Calculate error percentage safely.
        double errorPercentage = totalLogs == 0
                ? 0.0
                : (errorCount * 100.0) / totalLogs;

        log.info("Log summary generated. totalLogs={}, errorCount={}",
                totalLogs, errorCount);

        return new LogSummaryResponse(
                totalLogs,
                levelCounts,
                errorCount,
                errorPercentage
        );
    }

    /**
     * Finds the services generating the highest number of logs.
     *
     * @param limit     maximum number of services to return
     * @param startTime optional start timestamp
     * @param endTime   optional end timestamp
     * @return services sorted by log count in descending order
     */
    public List<TopServiceResponse> getTopServices(
            int limit,
            Instant startTime,
            Instant endTime) {

        log.info("Generating top services report. limit={}, startTime={}, endTime={}",
                limit, startTime, endTime);

        // Build conditions to exclude missing or empty service names.
        List<Criteria> criteriaList = new ArrayList<>();

        criteriaList.add(
                Criteria.where("service")
                        .exists(true)
                        .ne(null)
                        .ne("")
        );

        // Add time range conditions only when supplied.
        if (startTime != null && endTime != null) {
            criteriaList.add(
                    Criteria.where("timestamp")
                            .gte(startTime)
                            .lte(endTime)
            );
        } else if (startTime != null) {
            criteriaList.add(
                    Criteria.where("timestamp").gte(startTime)
            );
        } else if (endTime != null) {
            criteriaList.add(
                    Criteria.where("timestamp").lte(endTime)
            );
        }

        // Combine all conditions into one MongoDB match stage.
        Criteria combinedCriteria = new Criteria().andOperator(
                criteriaList.toArray(new Criteria[0])
        );

        // Construct the aggregation pipeline:
        // 1. Match documents using our filters.
        // 2. Group documents by service.
        // 3. Count logs in each service group.
        // 4. Sort groups by count, highest first.
        // 5. Return only the requested number of services.
        Aggregation aggregation = Aggregation.newAggregation(
                match(combinedCriteria),
                group("service").count().as("count"),
                Aggregation.sort(
                        org.springframework.data.domain.Sort.Direction.DESC,
                        "count"
                ),
                Aggregation.limit(limit)
        );

        // Execute the pipeline in MongoDB.
        AggregationResults<TopServiceAggregationResult> results =
                mongoTemplate.aggregate(
                        aggregation,
                        "logs",
                        TopServiceAggregationResult.class
                );

        // Convert MongoDB aggregation results into our API response DTOs.
        List<TopServiceResponse> topServices = results.getMappedResults()
                .stream()
                .map(result -> new TopServiceResponse(
                        result.getService(),
                        result.getCount()
                ))
                .toList();

        log.info("Top services report generated. servicesReturned={}",
                topServices.size());

        return topServices;
    }

    /**
     * Maps MongoDB severity aggregation results.
     *
     * Example: { "_id": "ERROR", "count": 10 }
     */
    public static class LevelCountResult {

        private String id;
        private long count;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }
    }

    /**
     * Maps MongoDB service aggregation results.
     *
     * MongoDB's group stage returns the service name in "_id".
     * @Id maps this field to the Java service property.
     */
    public static class TopServiceAggregationResult {

        @Id
        private String service;

        private long count;

        public String getService() {
            return service;
        }

        public void setService(String service) {
            this.service = service;
        }

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }
    }


    // Maximum number of timeline buckets returned by the API.
    private static final int MAX_BUCKETS = 200;

    /**
     * Generates a continuous timeline of log counts.
     *
     * Supports predefined ranges and custom start/end timestamps.
     */
    public LogTimelineResponse getTimeline(
            String range,
            Instant requestedStartTime,
            Instant requestedEndTime) {

        log.info("Generating log timeline. range={}, startTime={}, endTime={}",
                range, requestedStartTime, requestedEndTime);

        Instant from;
        Instant to;
        String selectedRange;

        // Custom range: both timestamps must be supplied together.
        if (requestedStartTime != null || requestedEndTime != null) {

            if (range != null && !range.isBlank()) {
                throw new IllegalArgumentException(
                        "Use either range or custom timestamps, not both"
                );
            }

            if (requestedStartTime == null || requestedEndTime == null) {
                throw new IllegalArgumentException(
                        "Both startTime and endTime are required for a custom range"
                );
            }

            if (!requestedStartTime.isBefore(requestedEndTime)) {
                throw new IllegalArgumentException(
                        "startTime must be before endTime"
                );
            }

            from = requestedStartTime;
            to = requestedEndTime;
            selectedRange = "custom";

        } else {

            // Use the last 15 minutes when the client doesn't specify a range.
            selectedRange = (range == null || range.isBlank())
                    ? "15m"
                    : range.trim().toLowerCase(Locale.ROOT);

            Duration selectedDuration = switch (selectedRange) {
                case "15m" -> Duration.ofMinutes(15);
                case "1h" -> Duration.ofHours(1);
                case "4h" -> Duration.ofHours(4);
                case "24h" -> Duration.ofHours(24);
                case "7d" -> Duration.ofDays(7);
                case "15d" -> Duration.ofDays(15);
                case "30d" -> Duration.ofDays(30);

                default -> throw new IllegalArgumentException(
                        "Unsupported range. Use 15m, 1h, 4h, 24h, 7d, 15d or 30d"
                );
            };

            // Capture the current time once for a consistent query.
            to = Instant.now();
            from = to.minus(selectedDuration);
        }

        // Select an appropriate bucket size based on the requested duration.
        TimelineInterval interval = chooseInterval(
                Duration.between(from, to)
        );

        // Align the first bucket to the same UTC boundary used by MongoDB.
        Instant alignedFrom = alignToBucket(from, interval.duration);

        // Calculate how many buckets the response would contain.
        long bucketCount = calculateBucketCount(
                alignedFrom, to, interval.duration
        );

        if (bucketCount > MAX_BUCKETS) {
            throw new IllegalArgumentException(
                    "Requested time range produces too many buckets. "
                            + "Maximum allowed is " + MAX_BUCKETS
            );
        }

        // Build the MongoDB timestamp filter.
        // The upper boundary is exclusive to prevent duplicate counting
        // between adjacent time ranges.
        Document timestampFilter = new Document(
                "$gte", Date.from(from)
        ).append(
                "$lt", Date.from(to)
        );

        Document matchStage = new Document(
                "$match",
                new Document("timestamp", timestampFilter)
        );

        // Group logs into UTC time buckets using MongoDB $dateTrunc.
        Document dateTrunc = new Document(
                "date", "$timestamp"
        ).append(
                "unit", interval.mongoUnit
        ).append(
                "binSize", interval.binSize
        ).append(
                "timezone", "UTC"
        );

        Document groupStage = new Document(
                "$group",
                new Document(
                        "_id",
                        new Document("$dateTrunc", dateTrunc)
                ).append(
                        "count",
                        new Document("$sum", 1)
                )
        );

        // Sort the grouped buckets chronologically.
        Document sortStage = new Document(
                "$sort",
                new Document("_id", 1)
        );

        List<Document> pipeline = List.of(
                matchStage,
                groupStage,
                sortStage
        );

        log.info("Executing timeline aggregation. interval={}, bucketSize={}",
                interval.label, interval.binSize);

        // Execute the aggregation directly in MongoDB.
        List<Document> aggregationResults =
                mongoTemplate.getCollection("logs")
                        .aggregate(pipeline, Document.class)
                        .into(new ArrayList<>());

        // Store MongoDB counts in a Map for fast bucket lookup.
        Map<Instant, Long> counts = new HashMap<>();

        for (Document result : aggregationResults) {

            Date bucketDate = result.getDate("_id");
            Number count = result.get("count", Number.class);

            if (bucketDate != null && count != null) {
                counts.put(
                        bucketDate.toInstant(),
                        count.longValue()
                );
            }
        }

        // Fill missing time buckets with zero counts.
        List<LogTimelineBucket> buckets = new ArrayList<>();

        for (Instant bucketTime = alignedFrom;
             bucketTime.isBefore(to);
             bucketTime = bucketTime.plus(interval.duration)) {

            long count = counts.getOrDefault(bucketTime, 0L);

            // A bucket is complete only if the entire bucket falls
            // inside the originally requested time range.
            boolean isComplete =
                    !bucketTime.isBefore(from)
                            && !bucketTime.plus(interval.duration).isAfter(to);

            buckets.add(
                    new LogTimelineBucket(
                            bucketTime,
                            count,
                            isComplete
                    )
            );
        }

        log.info("Timeline generated. range={}, interval={}, bucketsReturned={}",
                selectedRange, interval.label, buckets.size());

        return new LogTimelineResponse(
                alignedFrom,
                to,
                selectedRange,
                interval.label,
                buckets
        );
    }

    /**
     * Selects an interval that keeps the timeline readable.
     */
    private TimelineInterval chooseInterval(Duration duration) {

        if (duration.compareTo(Duration.ofHours(1)) <= 0) {
            return TimelineInterval.ONE_MINUTE;
        }

        if (duration.compareTo(Duration.ofHours(4)) <= 0) {
            return TimelineInterval.FIVE_MINUTES;
        }

        if (duration.compareTo(Duration.ofHours(24)) <= 0) {
            return TimelineInterval.FIFTEEN_MINUTES;
        }

        if (duration.compareTo(Duration.ofDays(7)) <= 0) {
            return TimelineInterval.ONE_HOUR;
        }

        if (duration.compareTo(Duration.ofDays(15)) <= 0) {
            return TimelineInterval.THREE_HOURS;
        }

        if (duration.compareTo(Duration.ofDays(30)) <= 0) {
            return TimelineInterval.SIX_HOURS;
        }

        if (duration.compareTo(Duration.ofDays(200)) <= 0) {
            return TimelineInterval.ONE_DAY;
        }

        throw new IllegalArgumentException(
                "Custom time range cannot exceed 200 days"
        );
    }

    /**
     * Aligns an instant to the beginning of its UTC time bucket.
     *
     * MongoDB $dateTrunc uses the UTC reference boundary.
     */
    private Instant alignToBucket(Instant time, Duration step) {

        long stepSeconds = step.getSeconds();

        long alignedEpochSeconds =
                Math.floorDiv(time.getEpochSecond(), stepSeconds)
                        * stepSeconds;

        return Instant.ofEpochSecond(alignedEpochSeconds);
    }

    /**
     * Calculates the number of buckets required to cover the range.
     */
    private long calculateBucketCount(
            Instant alignedFrom,
            Instant to,
            Duration step) {

        Duration totalDuration = Duration.between(alignedFrom, to);

        long totalNanos = totalDuration.toNanos();
        long stepNanos = step.toNanos();

        // Ceiling division includes the final partially covered bucket.
        return (totalNanos + stepNanos - 1) / stepNanos;
    }

    /**
     * Supported MongoDB date truncation intervals.
     *
     * binSize allows intervals such as 5 minutes or 3 hours.
     */
    private enum TimelineInterval {

        ONE_MINUTE("1m", "minute", 1, Duration.ofMinutes(1)),
        FIVE_MINUTES("5m", "minute", 5, Duration.ofMinutes(5)),
        FIFTEEN_MINUTES("15m", "minute", 15, Duration.ofMinutes(15)),
        ONE_HOUR("1h", "hour", 1, Duration.ofHours(1)),
        THREE_HOURS("3h", "hour", 3, Duration.ofHours(3)),
        SIX_HOURS("6h", "hour", 6, Duration.ofHours(6)),
        ONE_DAY("1d", "day", 1, Duration.ofDays(1));

        private final String label;
        private final String mongoUnit;
        private final int binSize;
        private final Duration duration;

        TimelineInterval(
                String label,
                String mongoUnit,
                int binSize,
                Duration duration) {

            this.label = label;
            this.mongoUnit = mongoUnit;
            this.binSize = binSize;
            this.duration = duration;
        }
    }

}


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
}

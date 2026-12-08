
package com.loglens.controller;

import com.loglens.dto.response.LogSummaryResponse;
import com.loglens.dto.response.TopServiceResponse;
import com.loglens.dto.response.LogTimelineResponse;
import com.loglens.service.LogStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * REST controller for LogLens statistics and analytics APIs.
 */
@RestController
@RequestMapping("/api/logs/stats")
@RequiredArgsConstructor
@Slf4j
public class LogStatisticsController {

    private final LogStatisticsService logStatisticsService;

    /**
     * Returns log counts grouped by severity.
     */
    @GetMapping("/summary")
    public LogSummaryResponse getSummary(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant startTime,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant endTime
    ) {

        log.info("Received log summary request. startTime={}, endTime={}",
                startTime, endTime);

        // Validate the requested time range.
        validateTimeRange(startTime, endTime);

        return logStatisticsService.getSummary(startTime, endTime);
    }

    /**
     * Returns services generating the highest number of logs.
     *
     * Default limit is 5 and maximum allowed limit is 50.
     */
    @GetMapping("/top-services")
    public List<TopServiceResponse> getTopServices(

            @RequestParam(defaultValue = "5")
            int limit,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant startTime,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant endTime
    ) {

        log.info("Received top services request. limit={}, startTime={}, endTime={}",
                limit, startTime, endTime);

        // Validate the requested result limit.
        if (limit < 1 || limit > 50) {
            throw new IllegalArgumentException(
                    "limit must be between 1 and 50"
            );
        }

        // Validate the requested time range.
        validateTimeRange(startTime, endTime);

        return logStatisticsService.getTopServices(
                limit,
                startTime,
                endTime
        );
    }

    /**
     * Ensures the start timestamp is not after the end timestamp.
     */
    private void validateTimeRange(Instant startTime, Instant endTime) {

        if (startTime != null && endTime != null
                && startTime.isAfter(endTime)) {

            throw new IllegalArgumentException(
                    "startTime must be before or equal to endTime"
            );
        }
    }


    /**
     * Returns log counts grouped into continuous time buckets.
     *
     * Supports predefined ranges or custom timestamps.
     * Defaults to the last 15 minutes.
     */
    @GetMapping("/timeline")
    public LogTimelineResponse getTimeline(

            @RequestParam(required = false)
            String range,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant startTime,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant endTime
    ) {

        log.info("Received timeline request. range={}, startTime={}, endTime={}",
                range, startTime, endTime);

        // Delegate range resolution, aggregation and gap-filling to the service.
        return logStatisticsService.getTimeline(
                range,
                startTime,
                endTime
        );
    }

}

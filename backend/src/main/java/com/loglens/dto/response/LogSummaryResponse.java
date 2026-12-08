
package com.loglens.dto.response;

import com.loglens.model.LogLevel;

import java.util.Map;

/**
 * Response DTO for the LogLens summary statistics API.
 *
 * Contains the total number of logs, counts grouped by severity,
 * combined ERROR and FATAL count, and error percentage.
 */
public record LogSummaryResponse(

        // Total number of matching log documents.
        long totalLogs,

        // Count of logs grouped by their severity level.
        Map<LogLevel, Long> levelCounts,

        // Combined count of ERROR and FATAL logs.
        long errorCount,

        // Percentage of ERROR and FATAL logs among all logs.
        double errorPercentage

) {
}

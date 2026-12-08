
package com.loglens.dto.response;

import java.time.Instant;
import java.util.List;

/**
 * Response DTO for the timeline statistics API.
 */
public record LogTimelineResponse(

        // Aligned starting timestamp of the returned timeline.
        Instant from,

        // Requested ending timestamp (exclusive).
        Instant to,

        // Selected predefined range or "custom".
        String range,

        // Automatically selected aggregation interval.
        String interval,

        // Continuous chronological list of buckets.
        List<LogTimelineBucket> buckets

) {
}

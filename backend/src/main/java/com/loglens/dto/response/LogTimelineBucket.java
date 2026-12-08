
package com.loglens.dto.response;

import java.time.Instant;

/**
 * Represents one time bucket in the log timeline.
 */
public record LogTimelineBucket(

        // Starting timestamp of this bucket.
        Instant time,

        // Number of logs found in this bucket.
        long count,

        // True when the complete bucket falls within the requested range.
        boolean isComplete

) {
}

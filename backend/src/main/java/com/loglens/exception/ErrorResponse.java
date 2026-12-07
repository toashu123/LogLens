
package com.loglens.exception;

import java.time.Instant;

// Standard structure for all API error responses
public record ErrorResponse(

        Instant timestamp,
        int status,
        String error,
        String message,
        String path

) {
}

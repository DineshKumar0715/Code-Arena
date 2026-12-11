package com.dinesh.codearena.exception;

import java.time.Instant;

/**
 * Standardized JSON payload returned for API errors.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path
) {
}


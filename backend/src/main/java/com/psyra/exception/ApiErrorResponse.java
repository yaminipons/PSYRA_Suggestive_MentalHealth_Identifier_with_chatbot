package com.psyra.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Standardized JSON error payload returned by the REST API.
 */
public record ApiErrorResponse(
    int status,
    String error,
    String message,
    String path,
    Instant timestamp,
    Map<String, String> fieldErrors
) {
    public ApiErrorResponse(int status, String error, String message, String path) {
        this(status, error, message, path, Instant.now(), Map.of());
    }
}

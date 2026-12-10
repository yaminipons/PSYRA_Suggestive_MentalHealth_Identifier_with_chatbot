package com.psyra.dto;

import java.time.Instant;

/**
 * Response returned by the PSYRA AI Companion endpoint.
 */
public record ChatResponse(
    String sessionId,
    String reply,
    String modelUsed,
    boolean safetyTriggered,
    boolean historySaved,
    Instant timestamp
) {
}

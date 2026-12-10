package com.psyra.dto;

import java.time.Instant;

public record ChatSessionDto(
    String sessionId,
    String sessionTitle,
    Instant createdAt
) {
}

package com.psyra.dto;

import java.time.Instant;

/**
 * Public-safe representation of an authenticated user.
 */
public record UserDto(
    String userId,
    String fullName,
    String email,
    Instant createdAt,
    String theme
) {
}

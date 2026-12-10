package com.psyra.dto;

import java.time.Instant;

/**
 * Detailed user profile summary returned by /api/profile.
 */
public record ProfileDto(
    String userId,
    String fullName,
    String email,
    Instant createdAt,
    Instant updatedAt,
    int totalAssessments,
    int totalJournalEntries
) {
}

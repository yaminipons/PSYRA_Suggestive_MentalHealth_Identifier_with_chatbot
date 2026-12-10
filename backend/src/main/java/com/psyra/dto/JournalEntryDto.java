package com.psyra.dto;

import java.time.Instant;

/**
 * Response representation of a user's personal journal entry.
 */
public record JournalEntryDto(
    String journalId,
    String title,
    String content,
    Instant createdAt,
    Instant updatedAt
) {
}

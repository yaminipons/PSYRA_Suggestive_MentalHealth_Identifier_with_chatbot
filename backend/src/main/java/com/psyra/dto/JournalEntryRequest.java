package com.psyra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload to create or update a personal journal entry.
 */
public record JournalEntryRequest(
    @NotBlank(message = "Please add a title for your journal entry.")
    @Size(max = 200, message = "Title cannot exceed 200 characters.")
    String title,

    @NotBlank(message = "Journal content cannot be empty.")
    @Size(max = 15000, message = "Journal entry is too long (maximum 15,000 characters).")
    String content
) {
}

package com.psyra.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * DTO for reading and updating user theme, music, activity, and AI consent preferences.
 */
public record UserPreferencesDto(
    @Pattern(regexp = "^(light|dark)$", message = "Theme must be either 'light' or 'dark'.")
    String theme,

    @Size(max = 60, message = "Music preference is too long.")
    String musicPreference,

    @Size(max = 10, message = "You can save up to 10 preferred activities.")
    List<@Size(max = 100) String> preferredActivities,

    Boolean allowAssessmentContext,
    Boolean allowChatHistory,
    Instant updatedAt
) {
}

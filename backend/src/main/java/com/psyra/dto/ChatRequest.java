package com.psyra.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Chat request sent from the frontend to the Spring Boot PSYRA AI Companion endpoint.
 */
public record ChatRequest(
    String sessionId,

    @NotBlank(message = "Please enter a message before sending.")
    @Size(max = 2000, message = "Message cannot exceed 2000 characters.")
    String message,

    boolean shareAssessmentContext,

    boolean saveHistory,

    @Size(max = 16, message = "Conversation context window is too large.")
    List<@Valid ContextTurn> recentTurns
) {
    public record ContextTurn(
        @NotBlank String role,
        @NotBlank @Size(max = 2000) String content
    ) {}
}

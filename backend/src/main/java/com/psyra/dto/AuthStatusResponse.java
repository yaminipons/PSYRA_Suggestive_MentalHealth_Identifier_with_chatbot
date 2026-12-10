package com.psyra.dto;

/**
 * Authentication status wrapper returned by /api/auth/me.
 */
public record AuthStatusResponse(
    boolean authenticated,
    UserDto user,
    boolean hasCompletedAssessment
) {
}

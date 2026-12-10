package com.psyra.dto;

/**
 * Music recommendation card metadata with external Spotify and YouTube links.
 */
public record MusicRecommendationDto(
    String id,
    String title,
    String subtitle,
    String category,
    String categoryLabel,
    String description,
    String spotifyUrl,
    String youtubeUrl,
    boolean recommendedForMood
) {
}

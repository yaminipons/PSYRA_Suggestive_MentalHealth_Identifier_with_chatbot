package com.psyra.dto;

import com.psyra.entity.EmotionCategory;

import java.time.Instant;
import java.util.List;

/**
 * Complete assessment result including category guidance, personalized recommendations, and answer details.
 */
public record AssessmentResponse(
    String assessmentId,
    EmotionCategory emotionCategory,
    String categoryLabel,
    int totalScore,
    String description,
    String supportiveMessage,
    List<String> recommendations,
    String recommendedMusicCategory,
    String disclaimer,
    Instant createdAt,
    List<AssessmentAnswerDto> answers
) {
}

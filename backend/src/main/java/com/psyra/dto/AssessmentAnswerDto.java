package com.psyra.dto;

/**
 * Detailed answer item returned with an assessment result or history view.
 */
public record AssessmentAnswerDto(
    int questionNumber,
    String questionText,
    String selectedOption,
    String selectedOptionText,
    int answerScore
) {
}

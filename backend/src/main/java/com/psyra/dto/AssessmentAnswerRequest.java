package com.psyra.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Single question answer submitted in an emotional assessment.
 */
public record AssessmentAnswerRequest(
    @Min(value = 1, message = "Question number must be between 1 and 5.")
    @Max(value = 5, message = "Question number must be between 1 and 5.")
    int questionNumber,

    @NotBlank(message = "Selected option is required.")
    @Pattern(regexp = "^[A-Ea-e]$", message = "Selected option must be A, B, C, D, or E.")
    String selectedOption
) {
}

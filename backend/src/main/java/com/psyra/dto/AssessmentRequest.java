package com.psyra.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request payload containing all 5 answers for an emotional check-in assessment.
 */
public record AssessmentRequest(
    @NotNull(message = "Assessment answers are required.")
    @Size(min = 5, max = 5, message = "Please answer all 5 questions before submitting.")
    List<@Valid AssessmentAnswerRequest> answers
) {
}

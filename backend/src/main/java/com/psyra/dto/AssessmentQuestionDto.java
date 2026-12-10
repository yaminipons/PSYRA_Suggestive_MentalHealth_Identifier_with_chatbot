package com.psyra.dto;

import java.util.List;

/**
 * Definition of one assessment question and its 5 options.
 */
public record AssessmentQuestionDto(
    int questionNumber,
    String questionText,
    List<OptionDto> options
) {
    public record OptionDto(String code, String label) {}
}

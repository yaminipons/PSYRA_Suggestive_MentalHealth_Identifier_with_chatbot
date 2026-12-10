package com.psyra.service;

import com.psyra.config.AssessmentProperties;
import com.psyra.entity.EmotionCategory;
import com.psyra.service.AssessmentScoringService.ScoringResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AssessmentScoringServiceTest {

    private AssessmentScoringService scoringService;

    @BeforeEach
    void setUp() {
        scoringService = new AssessmentScoringService(new AssessmentProperties());
    }

    @Test
    void evaluatesHighPositiveResponsesAsHappy() {
        ScoringResult result = scoringService.evaluate(Map.of(
            1, "A",
            2, "A",
            3, "B",
            4, "A",
            5, "A"
        ));

        assertThat(result.category()).isEqualTo(EmotionCategory.HAPPY);
        assertThat(result.totalScore()).isEqualTo(24);
    }

    @Test
    void evaluatesBalancedResponsesAsNeutral() {
        ScoringResult result = scoringService.evaluate(Map.of(
            1, "C",
            2, "C",
            3, "C",
            4, "B",
            5, "B"
        ));

        assertThat(result.category()).isEqualTo(EmotionCategory.NEUTRAL);
        assertThat(result.totalScore()).isBetween(14, 19);
    }

    @Test
    void evaluatesOverwhelmedAndWorriedResponsesAsStressed() {
        ScoringResult result = scoringService.evaluate(Map.of(
            1, "C",
            2, "E",
            3, "C",
            4, "D",
            5, "D"
        ));

        assertThat(result.category()).isEqualTo(EmotionCategory.STRESSED);
    }

    @Test
    void evaluatesDrainedDisconnectedSadResponsesAsLow() {
        ScoringResult result = scoringService.evaluate(Map.of(
            1, "E",
            2, "C",
            3, "E",
            4, "E",
            5, "E"
        ));

        assertThat(result.category()).isEqualTo(EmotionCategory.LOW);
    }

    @Test
    void handlesConflictingModerateScoreWithStrongStressCueGracefully() {
        ScoringResult result = scoringService.evaluate(Map.of(
            1, "A",
            2, "E",
            3, "A",
            4, "D",
            5, "D"
        ));

        assertThat(result.category()).isEqualTo(EmotionCategory.STRESSED);
    }
}

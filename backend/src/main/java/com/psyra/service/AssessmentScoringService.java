package com.psyra.service;

import com.psyra.config.AssessmentProperties;
import com.psyra.dto.AssessmentQuestionDto;
import com.psyra.dto.AssessmentQuestionDto.OptionDto;
import com.psyra.entity.EmotionCategory;
import com.psyra.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Transparent, configurable Java scoring and classification algorithm for the 5-question emotional check-in.
 * Evaluates overall wellness score along with stress vs. low-mood signals to handle conflicting answers gracefully.
 * Note: This is a wellness self-reflection aid, not a clinical or diagnostic psychological instrument.
 */
@Service
public class AssessmentScoringService {

    public static final String WELLNESS_DISCLAIMER =
        "PSYRA is a gentle emotional self-reflection and wellness companion—not a clinical diagnostic tool, therapist, or substitute for professional care.";

    private static final List<AssessmentQuestionDto> QUESTIONS = List.of(
        new AssessmentQuestionDto(1, "How has your energy level been today?", List.of(
            new OptionDto("A", "Very energetic."),
            new OptionDto("B", "Fairly energetic."),
            new OptionDto("C", "Normal."),
            new OptionDto("D", "A little tired."),
            new OptionDto("E", "Completely drained.")
        )),
        new AssessmentQuestionDto(2, "How calm or relaxed have you felt today?", List.of(
            new OptionDto("A", "Very calm."),
            new OptionDto("B", "Mostly relaxed."),
            new OptionDto("C", "Neither calm nor stressed."),
            new OptionDto("D", "Somewhat stressed."),
            new OptionDto("E", "Very overwhelmed.")
        )),
        new AssessmentQuestionDto(3, "How connected have you felt to other people recently?", List.of(
            new OptionDto("A", "Very connected."),
            new OptionDto("B", "Fairly connected."),
            new OptionDto("C", "Neutral."),
            new OptionDto("D", "A little disconnected."),
            new OptionDto("E", "Very disconnected.")
        )),
        new AssessmentQuestionDto(4, "How would you describe your mood today?", List.of(
            new OptionDto("A", "Happy and positive."),
            new OptionDto("B", "Mostly okay."),
            new OptionDto("C", "Emotionally mixed."),
            new OptionDto("D", "Worried or stressed."),
            new OptionDto("E", "Sad or low.")
        )),
        new AssessmentQuestionDto(5, "What would help you most right now?", List.of(
            new OptionDto("A", "Something fun and uplifting."),
            new OptionDto("B", "A quiet moment to relax."),
            new OptionDto("C", "Help organizing my thoughts."),
            new OptionDto("D", "A way to release stress."),
            new OptionDto("E", "Someone supportive to talk to.")
        ))
    );

    private static final Map<EmotionCategory, CategoryGuidance> GUIDANCE_MAP = Map.of(
        EmotionCategory.HAPPY, new CategoryGuidance(
            "Happy & Uplifted",
            "You seem to be carrying bright energy and a positive emotional balance today.",
            "It's wonderful to notice moments when things feel lighter. Take a moment to savor this feeling and share a little kindness with yourself.",
            List.of(
                "Listen to uplifting music.",
                "Write a gratitude journal.",
                "Try creative doodling.",
                "Celebrate small achievements.",
                "Explore positive activities."
            ),
            "HAPPY_UPLIFTING"
        ),
        EmotionCategory.NEUTRAL, new CategoryGuidance(
            "Neutral & Steady",
            "Your responses suggest a balanced, steady, or mixed emotional space right now.",
            "Feeling steady or in-between is completely natural. Gentle curiosity or a calm pause can help you tune in to what feels nourishing today.",
            List.of(
                "Practice mindfulness.",
                "Try a new hobby.",
                "Explore reflection prompts.",
                "Listen to relaxing music.",
                "Take a refreshing break."
            ),
            "RELAXING"
        ),
        EmotionCategory.STRESSED, new CategoryGuidance(
            "Stressed & Overloaded",
            "You may be carrying tension, worry, or mental overload at the moment.",
            "You don't have to solve everything all at once. Slowing down for even a few gentle breaths can give your mind a little room to settle.",
            List.of(
                "Practice guided breathing.",
                "Listen to calming music.",
                "Try a short doodling activity.",
                "Write down current concerns.",
                "Take short breaks."
            ),
            "STRESS_RELIEF"
        ),
        EmotionCategory.LOW, new CategoryGuidance(
            "Low & Seeking Comfort",
            "Your energy or mood feels heavy or quiet right now, and you deserve gentle care.",
            "On heavier days, small and kind steps matter most. Be patient with yourself—PSYRA is right here to hold space with you.",
            List.of(
                "Try gentle self-care activities.",
                "Listen to comforting music.",
                "Write a journal entry.",
                "Start with small achievable tasks.",
                "Talk with the PSYRA AI companion."
            ),
            "COMFORT_PEACEFUL"
        )
    );

    private final AssessmentProperties properties;

    public AssessmentScoringService(AssessmentProperties properties) {
        this.properties = properties;
    }

    public List<AssessmentQuestionDto> getQuestions() {
        return QUESTIONS;
    }

    public String getQuestionText(int questionNumber) {
        return QUESTIONS.stream()
            .filter(q -> q.questionNumber() == questionNumber)
            .map(AssessmentQuestionDto::questionText)
            .findFirst()
            .orElse("Question " + questionNumber);
    }

    public String getOptionLabel(int questionNumber, String optionCode) {
        return QUESTIONS.stream()
            .filter(q -> q.questionNumber() == questionNumber)
            .flatMap(q -> q.options().stream())
            .filter(o -> o.code().equalsIgnoreCase(optionCode))
            .map(OptionDto::label)
            .findFirst()
            .orElse(optionCode);
    }

    public int scoreOption(String option) {
        return switch (option.toUpperCase()) {
            case "A" -> 5;
            case "B" -> 4;
            case "C" -> 3;
            case "D" -> 2;
            case "E" -> 1;
            default -> throw new BadRequestException("Invalid answer option: " + option);
        };
    }

    public ScoringResult evaluate(Map<Integer, String> answersByQuestion) {
        int rawTotal = 0;
        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (int q = 1; q <= 5; q++) {
            String opt = answersByQuestion.get(q);
            int score = scoreOption(opt);
            double weight = properties.getQuestionWeights().getWeightForQuestion(q);
            rawTotal += score;
            weightedSum += score * weight;
            totalWeight += weight;
        }

        // Normalize weighted average back onto the 5..25 scale for transparent threshold comparison
        double normalizedWeightedScore = (totalWeight > 0) ? (weightedSum / totalWeight) * 5.0 : rawTotal;

        String q1 = answersByQuestion.get(1);
        String q2 = answersByQuestion.get(2);
        String q3 = answersByQuestion.get(3);
        String q4 = answersByQuestion.get(4);
        String q5 = answersByQuestion.get(5);

        double stressSignal = computeStressSignal(q2, q4, q5);
        double lowSignal = computeLowSignal(q1, q3, q4, q5);

        EmotionCategory category = classify(normalizedWeightedScore, stressSignal, lowSignal, q1, q2, q4);
        return new ScoringResult(category, rawTotal, normalizedWeightedScore, stressSignal, lowSignal);
    }

    private double computeStressSignal(String q2, String q4, String q5) {
        double signal = 0.0;
        if ("D".equals(q2)) signal += 1.2;
        if ("E".equals(q2)) signal += 2.0;
        if ("D".equals(q4)) signal += 1.6;
        if ("C".equals(q5)) signal += 0.8;
        if ("D".equals(q5)) signal += 1.5;
        return signal;
    }

    private double computeLowSignal(String q1, String q3, String q4, String q5) {
        double signal = 0.0;
        if ("D".equals(q1)) signal += 0.8;
        if ("E".equals(q1)) signal += 1.6;
        if ("D".equals(q3)) signal += 0.8;
        if ("E".equals(q3)) signal += 1.4;
        if ("E".equals(q4)) signal += 2.0;
        if ("E".equals(q5)) signal += 1.3;
        return signal;
    }

    private EmotionCategory classify(
        double weightedScore,
        double stressSignal,
        double lowSignal,
        String q1,
        String q2,
        String q4
    ) {
        // Handle high overall score, while respecting explicit distress signals in conflicting responses
        if (weightedScore >= properties.getHappyMinScore()) {
            if (stressSignal >= 2.5) {
                return EmotionCategory.STRESSED;
            }
            if (lowSignal >= 2.5) {
                return EmotionCategory.LOW;
            }
            if (stressSignal <= 1.2 && lowSignal <= 1.0 && !"D".equals(q4) && !"E".equals(q4)) {
                return EmotionCategory.HAPPY;
            }
            return EmotionCategory.NEUTRAL;
        }

        // Moderate score band: neutral unless clear stress or low-mood conflict appears
        if (weightedScore >= properties.getNeutralMinScore()) {
            if (stressSignal >= 2.5 && stressSignal >= lowSignal) {
                return EmotionCategory.STRESSED;
            }
            if (lowSignal >= 2.5 && lowSignal > stressSignal) {
                return EmotionCategory.LOW;
            }
            return EmotionCategory.NEUTRAL;
        }

        // Lower wellness band: distinguish STRESSED vs. LOW cleanly
        if (stressSignal > lowSignal) {
            return EmotionCategory.STRESSED;
        }
        if (lowSignal > stressSignal) {
            return EmotionCategory.LOW;
        }
        // Deterministic tie-breaker based on primary mood/calmness/energy cues
        if ("D".equals(q4) || "E".equals(q2)) {
            return EmotionCategory.STRESSED;
        }
        if ("E".equals(q4) || "E".equals(q1)) {
            return EmotionCategory.LOW;
        }
        return EmotionCategory.STRESSED;
    }

    public CategoryGuidance getGuidance(EmotionCategory category) {
        return GUIDANCE_MAP.getOrDefault(category, GUIDANCE_MAP.get(EmotionCategory.NEUTRAL));
    }

    public record ScoringResult(
        EmotionCategory category,
        int totalScore,
        double weightedScore,
        double stressSignal,
        double lowSignal
    ) {}

    public record CategoryGuidance(
        String label,
        String description,
        String supportiveMessage,
        List<String> recommendations,
        String recommendedMusicCategory
    ) {}
}

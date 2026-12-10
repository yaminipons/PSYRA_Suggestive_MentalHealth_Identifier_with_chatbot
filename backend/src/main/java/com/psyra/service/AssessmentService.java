package com.psyra.service;

import com.psyra.dto.AssessmentAnswerDto;
import com.psyra.dto.AssessmentAnswerRequest;
import com.psyra.dto.AssessmentQuestionDto;
import com.psyra.dto.AssessmentRequest;
import com.psyra.dto.AssessmentResponse;
import com.psyra.entity.Assessment;
import com.psyra.entity.AssessmentAnswer;
import com.psyra.entity.EmotionCategory;
import com.psyra.entity.User;
import com.psyra.exception.BadRequestException;
import com.psyra.exception.ResourceNotFoundException;
import com.psyra.repository.AssessmentRepository;
import com.psyra.repository.UserRepository;
import com.psyra.service.AssessmentScoringService.CategoryGuidance;
import com.psyra.service.AssessmentScoringService.ScoringResult;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages submission, MongoDB persistence, and user-scoped retrieval of emotional assessments.
 */
@Service
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final UserRepository userRepository;
    private final AssessmentScoringService scoringService;

    public AssessmentService(
        AssessmentRepository assessmentRepository,
        UserRepository userRepository,
        AssessmentScoringService scoringService
    ) {
        this.assessmentRepository = assessmentRepository;
        this.userRepository = userRepository;
        this.scoringService = scoringService;
    }

    public List<AssessmentQuestionDto> getQuestions() {
        return scoringService.getQuestions();
    }

    public AssessmentResponse submitAssessment(String userId, AssessmentRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        Map<Integer, String> answersByQuestion = new HashMap<>();
        for (AssessmentAnswerRequest item : request.answers()) {
            if (answersByQuestion.containsKey(item.questionNumber())) {
                throw new BadRequestException("Duplicate answer for question " + item.questionNumber() + ".");
            }
            answersByQuestion.put(item.questionNumber(), item.selectedOption().trim().toUpperCase());
        }

        for (int q = 1; q <= 5; q++) {
            if (!answersByQuestion.containsKey(q)) {
                throw new BadRequestException("Missing answer for question " + q + ".");
            }
        }

        ScoringResult result = scoringService.evaluate(answersByQuestion);

        Assessment assessment = new Assessment();
        assessment.setUserId(user.getUserId());
        assessment.setEmotionCategory(result.category());
        assessment.setTotalScore(result.totalScore());
        assessment.setCreatedAt(Instant.now());

        for (int q = 1; q <= 5; q++) {
            String opt = answersByQuestion.get(q);
            AssessmentAnswer answer = new AssessmentAnswer(q, opt, scoringService.scoreOption(opt));
            assessment.addAnswer(answer);
        }

        Assessment saved = assessmentRepository.save(assessment);
        return toResponse(saved);
    }

    public List<AssessmentResponse> getHistory(String userId, String categoryFilter) {
        List<Assessment> assessments;
        if (categoryFilter != null && !categoryFilter.isBlank() && !"ALL".equalsIgnoreCase(categoryFilter)) {
            EmotionCategory category;
            try {
                category = EmotionCategory.valueOf(categoryFilter.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid emotion category filter: " + categoryFilter);
            }
            assessments = assessmentRepository.findByUserIdAndEmotionCategoryOrderByCreatedAtDesc(userId, category);
        } else {
            assessments = assessmentRepository.findByUserIdOrderByCreatedAtDesc(userId);
        }

        return assessments.stream().map(this::toResponse).toList();
    }

    public AssessmentResponse getAssessmentById(String userId, String assessmentId) {
        Assessment assessment = assessmentRepository.findByAssessmentIdAndUserId(assessmentId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Assessment not found."));
        return toResponse(assessment);
    }

    public AssessmentResponse getLatestOrNull(String userId) {
        return assessmentRepository.findTopByUserIdOrderByCreatedAtDesc(userId)
            .map(this::toResponse)
            .orElse(null);
    }

    private AssessmentResponse toResponse(Assessment assessment) {
        CategoryGuidance guidance = scoringService.getGuidance(assessment.getEmotionCategory());
        List<AssessmentAnswerDto> answerDtos = assessment.getAnswers().stream()
            .sorted(Comparator.comparingInt(AssessmentAnswer::getQuestionNumber))
            .map(a -> new AssessmentAnswerDto(
                a.getQuestionNumber(),
                scoringService.getQuestionText(a.getQuestionNumber()),
                a.getSelectedOption(),
                scoringService.getOptionLabel(a.getQuestionNumber(), a.getSelectedOption()),
                a.getAnswerScore()
            ))
            .toList();

        return new AssessmentResponse(
            assessment.getAssessmentId(),
            assessment.getEmotionCategory(),
            guidance.label(),
            assessment.getTotalScore(),
            guidance.description(),
            guidance.supportiveMessage(),
            guidance.recommendations(),
            guidance.recommendedMusicCategory(),
            AssessmentScoringService.WELLNESS_DISCLAIMER,
            assessment.getCreatedAt(),
            answerDtos
        );
    }
}

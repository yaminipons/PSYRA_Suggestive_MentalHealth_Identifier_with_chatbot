package com.psyra.controller;

import com.psyra.dto.AssessmentQuestionDto;
import com.psyra.dto.AssessmentRequest;
import com.psyra.dto.AssessmentResponse;
import com.psyra.service.AssessmentService;
import com.psyra.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoints for PSYRA's 5-question emotional assessment and user assessment history.
 */
@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @GetMapping("/questions")
    public ResponseEntity<List<AssessmentQuestionDto>> getQuestions() {
        return ResponseEntity.ok(assessmentService.getQuestions());
    }

    @PostMapping
    public ResponseEntity<AssessmentResponse> submitAssessment(@Valid @RequestBody AssessmentRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        AssessmentResponse response = assessmentService.submitAssessment(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<AssessmentResponse>> getHistory(
        @RequestParam(name = "category", required = false) String category
    ) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(assessmentService.getHistory(userId, category));
    }

    @GetMapping("/latest")
    public ResponseEntity<AssessmentResponse> getLatest() {
        String userId = SecurityUtils.getCurrentUserId();
        AssessmentResponse latest = assessmentService.getLatestOrNull(userId);
        if (latest == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(latest);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AssessmentResponse> getAssessment(@PathVariable("id") String id) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(assessmentService.getAssessmentById(userId, id));
    }
}

package com.psyra.repository;

import com.psyra.entity.Assessment;
import com.psyra.entity.EmotionCategory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface AssessmentRepository extends MongoRepository<Assessment, String> {
    List<Assessment> findByUserIdOrderByCreatedAtDesc(String userId);
    List<Assessment> findByUserIdAndEmotionCategoryOrderByCreatedAtDesc(String userId, EmotionCategory category);
    Optional<Assessment> findByAssessmentIdAndUserId(String assessmentId, String userId);
    Optional<Assessment> findTopByUserIdOrderByCreatedAtDesc(String userId);
    void deleteByUserId(String userId);
}

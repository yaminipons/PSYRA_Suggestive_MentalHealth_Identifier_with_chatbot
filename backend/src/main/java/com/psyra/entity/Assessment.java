package com.psyra.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Completed 5-question emotional assessment stored in the 'assessments' MongoDB collection.
 */
@Document(collection = "assessments")
@CompoundIndexes({
    @CompoundIndex(name = "idx_assessments_user_created", def = "{'userId': 1, 'createdAt': -1}"),
    @CompoundIndex(name = "idx_assessments_user_category", def = "{'userId': 1, 'emotionCategory': 1, 'createdAt': -1}")
})
public class Assessment {

    @Id
    private String assessmentId;

    @Indexed
    private String userId;

    private EmotionCategory emotionCategory;

    private Integer totalScore;

    @CreatedDate
    private Instant createdAt;

    private List<AssessmentAnswer> answers = new ArrayList<>();

    public Assessment() {
        this.createdAt = Instant.now();
    }

    public void addAnswer(AssessmentAnswer answer) {
        this.answers.add(answer);
    }

    public String getAssessmentId() {
        return assessmentId;
    }

    public void setAssessmentId(String assessmentId) {
        this.assessmentId = assessmentId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public EmotionCategory getEmotionCategory() {
        return emotionCategory;
    }

    public void setEmotionCategory(EmotionCategory emotionCategory) {
        this.emotionCategory = emotionCategory;
    }

    public Integer getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(Integer totalScore) {
        this.totalScore = totalScore;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public List<AssessmentAnswer> getAnswers() {
        return answers;
    }

    public void setAnswers(List<AssessmentAnswer> answers) {
        this.answers = answers;
    }
}

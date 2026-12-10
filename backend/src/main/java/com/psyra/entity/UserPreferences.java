package com.psyra.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * User preferences document stored in the 'user_preferences' MongoDB collection.
 */
@Document(collection = "user_preferences")
public class UserPreferences {

    @Id
    private String preferenceId;

    @Indexed(unique = true)
    private String userId;

    private String theme = "light";

    private String musicPreference = "RELAXING";

    private List<String> preferredActivities = new ArrayList<>();

    private boolean allowAssessmentContext = false;

    private boolean allowChatHistory = false;

    @LastModifiedDate
    private Instant updatedAt = Instant.now();

    public String getPreferenceId() {
        return preferenceId;
    }

    public void setPreferenceId(String preferenceId) {
        this.preferenceId = preferenceId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public String getMusicPreference() {
        return musicPreference;
    }

    public void setMusicPreference(String musicPreference) {
        this.musicPreference = musicPreference;
    }

    public List<String> getPreferredActivities() {
        return preferredActivities;
    }

    public void setPreferredActivities(List<String> preferredActivities) {
        this.preferredActivities = preferredActivities != null ? preferredActivities : new ArrayList<>();
    }

    public boolean isAllowAssessmentContext() {
        return allowAssessmentContext;
    }

    public void setAllowAssessmentContext(boolean allowAssessmentContext) {
        this.allowAssessmentContext = allowAssessmentContext;
    }

    public boolean isAllowChatHistory() {
        return allowChatHistory;
    }

    public void setAllowChatHistory(boolean allowChatHistory) {
        this.allowChatHistory = allowChatHistory;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}

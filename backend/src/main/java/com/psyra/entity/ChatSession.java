package com.psyra.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Optional consent-based AI companion chat session stored in the 'chat_sessions' MongoDB collection.
 */
@Document(collection = "chat_sessions")
@CompoundIndex(name = "idx_chat_sessions_user_created", def = "{'userId': 1, 'createdAt': -1}")
public class ChatSession {

    @Id
    private String sessionId;

    @Indexed
    private String userId;

    private String sessionTitle = "New Wellness Conversation";

    @CreatedDate
    private Instant createdAt = Instant.now();

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getSessionTitle() {
        return sessionTitle;
    }

    public void setSessionTitle(String sessionTitle) {
        this.sessionTitle = sessionTitle;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

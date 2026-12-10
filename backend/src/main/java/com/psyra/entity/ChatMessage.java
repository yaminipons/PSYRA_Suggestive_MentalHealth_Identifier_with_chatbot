package com.psyra.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Optional consent-based chat message stored in the 'chat_messages' MongoDB collection.
 */
@Document(collection = "chat_messages")
@CompoundIndex(name = "idx_chat_messages_session_created", def = "{'sessionId': 1, 'createdAt': 1}")
public class ChatMessage {

    @Id
    private String messageId;

    @Indexed
    private String sessionId;

    @Indexed
    private String userId;

    private ChatSender sender;

    private String messageContent;

    @CreatedDate
    private Instant createdAt = Instant.now();

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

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

    public ChatSender getSender() {
        return sender;
    }

    public void setSender(ChatSender sender) {
        this.sender = sender;
    }

    public String getMessageContent() {
        return messageContent;
    }

    public void setMessageContent(String messageContent) {
        this.messageContent = messageContent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

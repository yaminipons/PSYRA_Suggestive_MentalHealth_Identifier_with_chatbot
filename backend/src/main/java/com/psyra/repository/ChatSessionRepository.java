package com.psyra.repository;

import com.psyra.entity.ChatSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ChatSessionRepository extends MongoRepository<ChatSession, String> {
    List<ChatSession> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<ChatSession> findBySessionIdAndUserId(String sessionId, String userId);
    void deleteByUserId(String userId);
}

package com.psyra.service;

import com.psyra.dto.ChatMessageDto;
import com.psyra.dto.ChatRequest;
import com.psyra.dto.ChatResponse;
import com.psyra.dto.ChatSessionDto;
import com.psyra.entity.Assessment;
import com.psyra.entity.ChatMessage;
import com.psyra.entity.ChatSender;
import com.psyra.entity.ChatSession;
import com.psyra.entity.EmotionCategory;
import com.psyra.entity.User;
import com.psyra.exception.ResourceNotFoundException;
import com.psyra.repository.AssessmentRepository;
import com.psyra.repository.ChatMessageRepository;
import com.psyra.repository.ChatSessionRepository;
import com.psyra.repository.UserRepository;
import com.psyra.service.GrokService.GrokMessage;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates PSYRA AI Companion conversations, consent-based assessment context,
 * crisis safety interception, and optional consent-based MongoDB chat persistence.
 */
@Service
public class ChatService {

    private final GrokService grokService;
    private final CrisisSafetyService crisisSafetyService;
    private final UserRepository userRepository;
    private final AssessmentRepository assessmentRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;

    public ChatService(
        GrokService grokService,
        CrisisSafetyService crisisSafetyService,
        UserRepository userRepository,
        AssessmentRepository assessmentRepository,
        ChatSessionRepository chatSessionRepository,
        ChatMessageRepository chatMessageRepository
    ) {
        this.grokService = grokService;
        this.crisisSafetyService = crisisSafetyService;
        this.userRepository = userRepository;
        this.assessmentRepository = assessmentRepository;
        this.chatSessionRepository = chatSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
    }

    public ChatSessionDto createNewSession(String userId, String optionalTitle) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        ChatSession session = new ChatSession();
        session.setUserId(user.getUserId());
        String title = (optionalTitle != null && !optionalTitle.isBlank())
            ? optionalTitle.trim()
            : "New Wellness Conversation";
        if (title.length() > 160) {
            title = title.substring(0, 157) + "...";
        }
        session.setSessionTitle(title);
        session.setCreatedAt(Instant.now());
        ChatSession saved = chatSessionRepository.save(session);
        return new ChatSessionDto(saved.getSessionId(), saved.getSessionTitle(), saved.getCreatedAt());
    }

    public List<ChatSessionDto> getUserSessions(String userId) {
        return chatSessionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(s -> new ChatSessionDto(s.getSessionId(), s.getSessionTitle(), s.getCreatedAt()))
            .toList();
    }

    public List<ChatMessageDto> getSessionMessages(String userId, String sessionId) {
        ChatSession session = chatSessionRepository.findBySessionIdAndUserId(sessionId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Chat session not found."));
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(session.getSessionId()).stream()
            .map(m -> new ChatMessageDto(m.getMessageId(), m.getSender(), m.getMessageContent(), m.getCreatedAt()))
            .toList();
    }

    public void deleteSession(String userId, String sessionId) {
        ChatSession session = chatSessionRepository.findBySessionIdAndUserId(sessionId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Chat session not found."));
        chatMessageRepository.deleteBySessionId(session.getSessionId());
        chatSessionRepository.delete(session);
    }

    public ChatResponse sendMessage(String userId, ChatRequest request) {
        String userText = request.message().trim();

        // 1. Check crisis safety first — never rely solely on external AI for urgent self-harm intent
        if (crisisSafetyService.isCrisisDetected(userText)) {
            String safetyReply = crisisSafetyService.buildCrisisSupportMessage();
            String savedSessionId = persistIfConsented(userId, request, userText, safetyReply);
            return new ChatResponse(
                savedSessionId,
                safetyReply,
                "psyra-safety-guard",
                true,
                request.saveHistory(),
                Instant.now()
            );
        }

        // 2. Load optional assessment context ONLY when user explicitly consented
        EmotionCategory consentedCategory = null;
        if (request.shareAssessmentContext()) {
            consentedCategory = assessmentRepository.findTopByUserIdOrderByCreatedAtDesc(userId)
                .map(Assessment::getEmotionCategory)
                .orElse(null);
        }

        // 3. Build safe conversation history (either from persisted session or transient frontend window)
        List<GrokMessage> history = buildConversationHistory(userId, request);

        // 4. Call Grok backend service (never exposing API key; fails cleanly if unconfigured)
        String aiReply = grokService.generateReply(userText, history, consentedCategory);

        // 5. Persist messages only if user consented to saving chat history
        String savedSessionId = persistIfConsented(userId, request, userText, aiReply);

        return new ChatResponse(
            savedSessionId,
            aiReply,
            grokService.getConfiguredModel(),
            false,
            request.saveHistory(),
            Instant.now()
        );
    }

    private List<GrokMessage> buildConversationHistory(String userId, ChatRequest request) {
        List<GrokMessage> history = new ArrayList<>();
        if (request.sessionId() != null && !request.sessionId().isBlank()) {
            ChatSession session = chatSessionRepository.findBySessionIdAndUserId(request.sessionId(), userId)
                .orElse(null);
            if (session != null) {
                for (ChatMessage msg : chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(session.getSessionId())) {
                    String role = msg.getSender() == ChatSender.ASSISTANT ? "assistant" : "user";
                    history.add(new GrokMessage(role, msg.getMessageContent()));
                }
                return history;
            }
        }
        if (request.recentTurns() != null) {
            for (ChatRequest.ContextTurn turn : request.recentTurns()) {
                history.add(new GrokMessage(turn.role(), turn.content()));
            }
        }
        return history;
    }

    private String persistIfConsented(String userId, ChatRequest request, String userText, String assistantText) {
        if (!request.saveHistory()) {
            return request.sessionId();
        }

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        ChatSession session;
        if (request.sessionId() != null && !request.sessionId().isBlank()) {
            session = chatSessionRepository.findBySessionIdAndUserId(request.sessionId(), userId)
                .orElseGet(() -> createSessionEntity(user, userText));
        } else {
            session = createSessionEntity(user, userText);
        }

        Instant now = Instant.now();

        ChatMessage userMsg = new ChatMessage();
        userMsg.setSessionId(session.getSessionId());
        userMsg.setUserId(user.getUserId());
        userMsg.setSender(ChatSender.USER);
        userMsg.setMessageContent(userText);
        userMsg.setCreatedAt(now);
        chatMessageRepository.save(userMsg);

        ChatMessage botMsg = new ChatMessage();
        botMsg.setSessionId(session.getSessionId());
        botMsg.setUserId(user.getUserId());
        botMsg.setSender(ChatSender.ASSISTANT);
        botMsg.setMessageContent(assistantText);
        botMsg.setCreatedAt(now.plusMillis(1));
        chatMessageRepository.save(botMsg);

        return session.getSessionId();
    }

    private ChatSession createSessionEntity(User user, String seedMessage) {
        ChatSession session = new ChatSession();
        session.setUserId(user.getUserId());
        String snippet = seedMessage.length() > 48 ? seedMessage.substring(0, 45) + "..." : seedMessage;
        session.setSessionTitle(snippet);
        session.setCreatedAt(Instant.now());
        return chatSessionRepository.save(session);
    }
}

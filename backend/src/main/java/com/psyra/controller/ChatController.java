package com.psyra.controller;

import com.psyra.dto.ChatMessageDto;
import com.psyra.dto.ChatRequest;
import com.psyra.dto.ChatResponse;
import com.psyra.dto.ChatSessionDto;
import com.psyra.service.ChatService;
import com.psyra.service.GrokService;
import com.psyra.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST endpoints for the PSYRA AI Companion powered by xAI Grok.
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final GrokService grokService;

    public ChatController(ChatService chatService, GrokService grokService) {
        this.chatService = chatService;
        this.grokService = grokService;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
            "configured", grokService.isConfigured(),
            "model", grokService.getConfiguredModel()
        ));
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(chatService.sendMessage(userId, request));
    }

    @PostMapping("/new-session")
    public ResponseEntity<ChatSessionDto> newSession(@RequestBody(required = false) Map<String, String> body) {
        String userId = SecurityUtils.getCurrentUserId();
        String title = body != null ? body.get("title") : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(chatService.createNewSession(userId, title));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<ChatSessionDto>> sessions() {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(chatService.getUserSessions(userId));
    }

    @GetMapping("/sessions/{id}/messages")
    public ResponseEntity<List<ChatMessageDto>> sessionMessages(@PathVariable("id") String id) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(chatService.getSessionMessages(userId, id));
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable("id") String id) {
        String userId = SecurityUtils.getCurrentUserId();
        chatService.deleteSession(userId, id);
        return ResponseEntity.noContent().build();
    }
}

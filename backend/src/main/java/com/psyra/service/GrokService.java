package com.psyra.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.psyra.config.GrokProperties;
import com.psyra.entity.EmotionCategory;
import com.psyra.exception.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dedicated xAI Grok API integration service.
 * Handles API authentication, safe prompt construction, timeouts, response parsing, and error handling.
 */
@Service
public class GrokService {

    private static final Logger log = LoggerFactory.getLogger(GrokService.class);

    private static final String BASE_SYSTEM_PROMPT = """
        You are PSYRA ("Psychological Relief Assistant"), a compassionate, supportive, friendly, and non-judgmental emotional wellness companion.
        Your tagline is "The Chatbot That Holds Space for Every Emotion."

        Follow these principles in every response:
        1. Listen attentively without judging the user.
        2. Acknowledge and validate their emotions warmly.
        3. Respond using simple, warm, natural language—never clinical jargon or robotic templates.
        4. Avoid making assumptions about their life, background, or intent.
        5. Offer practical, gentle self-care suggestions when helpful (such as slow breathing, short breaks, hydration, journaling, or calming music).
        6. Encourage healthy coping strategies and small, manageable steps.
        7. Ask one gentle, open-ended follow-up question when appropriate.
        8. NEVER diagnose mental-health conditions or label disorders.
        9. NEVER claim to be a human therapist, counselor, doctor, or medical professional.
        10. NEVER recommend or comment on psychiatric or medical medication.
        11. Respect user privacy and never promise absolute confidentiality.
        12. Avoid generic, repetitive, or copy-pasted responses.
        13. Keep responses concise and comforting (usually 2–4 short paragraphs or bullet points) so the user is not overwhelmed.
        14. If the user expresses imminent self-harm or danger, respond empathetically and urge them to contact emergency services, a crisis helpline, or a trusted person immediately.""";

    private final GrokProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GrokService(GrokProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds())))
            .build();
    }

    public boolean isConfigured() {
        String key = properties.getApiKey();
        return key != null && !key.isBlank() && !key.contains("your_xai_grok_api_key");
    }

    public String getConfiguredModel() {
        return properties.getModel();
    }

    public String generateReply(
        String userMessage,
        List<GrokMessage> conversationHistory,
        EmotionCategory consentedCategory
    ) {
        if (!isConfigured()) {
            throw new ExternalServiceException(
                "PSYRA AI Companion is not configured yet: the GROK_API_KEY environment variable is missing. " +
                "Please set GROK_API_KEY on the backend server and restart to chat with Grok.",
                HttpStatus.SERVICE_UNAVAILABLE
            );
        }

        List<Map<String, String>> messages = buildMessages(userMessage, conversationHistory, consentedCategory);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", properties.getModel());
        payload.put("messages", messages);
        payload.put("temperature", properties.getTemperature());
        payload.put("max_tokens", properties.getMaxTokens());

        String requestBody;
        try {
            requestBody = objectMapper.writeValueAsString(payload);
        } catch (IOException ex) {
            throw new ExternalServiceException("Failed to prepare AI request payload.", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(properties.getApiUrl()))
            .timeout(Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds())))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + properties.getApiKey().trim())
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return parseResponse(response);
        } catch (HttpTimeoutException ex) {
            log.warn("Grok API request timed out after {}s", properties.getTimeoutSeconds());
            throw new ExternalServiceException(
                "The AI companion took too long to respond. Please try sending your message again in a moment.",
                HttpStatus.GATEWAY_TIMEOUT
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceException("The AI request was interrupted. Please try again.", HttpStatus.SERVICE_UNAVAILABLE);
        } catch (IOException ex) {
            log.error("Network error communicating with Grok API: {}", ex.getMessage());
            throw new ExternalServiceException(
                "Unable to reach the Grok AI service right now. Please check your internet connection and try again.",
                HttpStatus.BAD_GATEWAY
            );
        }
    }

    private List<Map<String, String>> buildMessages(
        String userMessage,
        List<GrokMessage> history,
        EmotionCategory consentedCategory
    ) {
        List<Map<String, String>> messages = new ArrayList<>();

        StringBuilder systemPrompt = new StringBuilder(BASE_SYSTEM_PROMPT);
        if (consentedCategory != null) {
            systemPrompt.append("\n\nOptional user-consented wellness context: The user's latest self-reflection check-in suggested the emotional category '")
                .append(consentedCategory.name())
                .append("'. Use this gently and subtly only if relevant to their message, without assuming it defines their whole day.");
        }

        messages.add(Map.of("role", "system", "content", systemPrompt.toString()));

        if (history != null) {
            int start = Math.max(0, history.size() - 12);
            for (int i = start; i < history.size(); i++) {
                GrokMessage turn = history.get(i);
                String role = "assistant".equalsIgnoreCase(turn.role()) ? "assistant" : "user";
                messages.add(Map.of("role", role, "content", turn.content()));
            }
        }

        messages.add(Map.of("role", "user", "content", userMessage));
        return messages;
    }

    private String parseResponse(HttpResponse<String> response) {
        int status = response.statusCode();
        String body = response.body() != null ? response.body() : "";

        if (status == 401 || status == 403) {
            log.error("Grok API authentication failed with status {}", status);
            throw new ExternalServiceException(
                "Grok API authentication failed. Please verify the GROK_API_KEY configuration on the server.",
                HttpStatus.BAD_GATEWAY
            );
        }
        if (status == 429) {
            log.warn("Grok API rate limit reached (429)");
            throw new ExternalServiceException(
                "The AI service is currently busy. Please wait a moment and try again.",
                HttpStatus.TOO_MANY_REQUESTS
            );
        }
        if (status < 200 || status >= 300) {
            log.error("Grok API returned HTTP {} with body: {}", status, body);
            throw new ExternalServiceException(
                "The AI companion encountered an upstream service error (HTTP " + status + "). Please try again shortly.",
                HttpStatus.BAD_GATEWAY
            );
        }

        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode choices = root.path("choices");
            if (choices.isArray() && !choices.isEmpty()) {
                String content = choices.get(0).path("message").path("content").asText("").trim();
                if (!content.isEmpty()) {
                    return content;
                }
            }
            throw new ExternalServiceException(
                "The AI companion returned an empty response. Please try again.",
                HttpStatus.BAD_GATEWAY
            );
        } catch (IOException ex) {
            log.error("Failed to parse Grok API JSON response: {}", ex.getMessage());
            throw new ExternalServiceException(
                "Received an unexpected response format from the AI service.",
                HttpStatus.BAD_GATEWAY
            );
        }
    }

    public record GrokMessage(String role, String content) {}
}

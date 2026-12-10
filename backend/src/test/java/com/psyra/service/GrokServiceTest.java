package com.psyra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.psyra.config.GrokProperties;
import com.psyra.entity.EmotionCategory;
import com.psyra.exception.ExternalServiceException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GrokServiceTest {

    @Test
    void missingApiKeyThrowsClearConfigurationErrorInsteadOfFakeReply() {
        GrokProperties props = new GrokProperties();
        props.setApiKey("");
        GrokService service = new GrokService(props, new ObjectMapper());

        assertThat(service.isConfigured()).isFalse();
        assertThatThrownBy(() -> service.generateReply("Hello", List.of(), null))
            .isInstanceOf(ExternalServiceException.class)
            .satisfies(ex -> {
                ExternalServiceException ese = (ExternalServiceException) ex;
                assertThat(ese.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                assertThat(ese.getMessage()).contains("GROK_API_KEY");
            });
    }

    @Test
    void sendsProperRequestAndParsesGrokResponseAndConsentedContext() throws Exception {
        AtomicReference<String> capturedAuth = new AtomicReference<>();
        AtomicReference<String> capturedBody = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            capturedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String json = """
                {
                  "id": "chatcmpl-test",
                  "choices": [
                    {
                      "index": 0,
                      "message": {
                        "role": "assistant",
                        "content": "It makes complete sense that today feels heavy. Would you like to try a slow breath together?"
                      }
                    }
                  ]
                }
                """;
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();

        try {
            GrokProperties props = new GrokProperties();
            props.setApiKey("test-xai-key-123");
            props.setModel("grok-3-mini");
            props.setApiUrl("http://localhost:" + server.getAddress().getPort() + "/v1/chat/completions");
            props.setTimeoutSeconds(5);

            GrokService service = new GrokService(props, new ObjectMapper());
            String reply = service.generateReply(
                "I feel overwhelmed with exams.",
                List.of(new GrokService.GrokMessage("user", "Hi PSYRA")),
                EmotionCategory.STRESSED
            );

            assertThat(reply).contains("Would you like to try a slow breath together?");
            assertThat(capturedAuth.get()).isEqualTo("Bearer test-xai-key-123");
            assertThat(capturedBody.get()).contains("grok-3-mini");
            assertThat(capturedBody.get()).contains("STRESSED");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void crisisSafetyServiceDetectsUrgentSelfHarmIntent() {
        CrisisSafetyService safety = new CrisisSafetyService();
        assertThat(safety.isCrisisDetected("I don't want to live anymore")).isTrue();
        assertThat(safety.isCrisisDetected("I feel stressed about my project deadline")).isFalse();
        assertThat(safety.buildCrisisSupportMessage()).contains("988").contains("emergency");
    }
}

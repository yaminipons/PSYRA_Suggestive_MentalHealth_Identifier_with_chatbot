package com.psyra.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.psyra.entity.User;
import com.psyra.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PsyraIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void unauthenticatedRequestsToProtectedApisAreRejected() throws Exception {
        mockMvc.perform(get("/api/journal"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/assessments/history"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/profile"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void fullUserJourneyRegistrationAssessmentJournalProfileAndIsolation() throws Exception {
        // 1. Register User A
        String registerPayload = """
            {
              "fullName": "Elena Vance",
              "email": "elena@example.com",
              "password": "Password123",
              "confirmPassword": "Password123"
            }
            """;

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("elena@example.com"))
            .andReturn();

        MockHttpSession elenaSession = (MockHttpSession) regResult.getRequest().getSession(false);
        assertThat(elenaSession).isNotNull();

        // Verify BCrypt hash stored in DB (never plain text)
        User savedElena = userRepository.findByEmailIgnoreCase("elena@example.com").orElseThrow();
        assertThat(savedElena.getPassword()).isNotEqualTo("Password123");
        assertThat(passwordEncoder.matches("Password123", savedElena.getPassword())).isTrue();

        // 2. Duplicate registration rejected with 409
        mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isConflict());

        // 3. Submit 5-question assessment
        String assessmentPayload = """
            {
              "answers": [
                {"questionNumber": 1, "selectedOption": "A"},
                {"questionNumber": 2, "selectedOption": "A"},
                {"questionNumber": 3, "selectedOption": "B"},
                {"questionNumber": 4, "selectedOption": "A"},
                {"questionNumber": 5, "selectedOption": "A"}
              ]
            }
            """;

        MvcResult assessResult = mockMvc.perform(post("/api/assessments")
                .session(elenaSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(assessmentPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.emotionCategory").value("HAPPY"))
            .andExpect(jsonPath("$.totalScore").value(24))
            .andReturn();

        long assessmentId = objectMapper.readTree(assessResult.getResponse().getContentAsString())
            .get("assessmentId").asLong();

        // 4. Create & update journal entry
        String journalCreate = """
            {
              "title": "Morning Gratitude",
              "content": "Enjoyed warm tea and a quiet morning walk."
            }
            """;

        MvcResult journalResult = mockMvc.perform(post("/api/journal")
                .session(elenaSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(journalCreate))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Morning Gratitude"))
            .andReturn();

        long journalId = objectMapper.readTree(journalResult.getResponse().getContentAsString())
            .get("journalId").asLong();

        mockMvc.perform(put("/api/journal/" + journalId)
                .session(elenaSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title": "Updated Gratitude", "content": "Still feeling calm and grateful."}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("Updated Gratitude"));

        // 5. Preferences update
        mockMvc.perform(put("/api/preferences")
                .session(elenaSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"theme": "dark", "preferredActivities": ["Listen to uplifting music."]}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.theme").value("dark"));

        // 6. Crisis safety guard responds cleanly even without Grok API key
        mockMvc.perform(post("/api/chat")
                .session(elenaSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"message": "I want to hurt myself", "shareAssessmentContext": false, "saveHistory": false}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.safetyTriggered").value(true));

        // 7. Unconfigured Grok key returns 503 with clear message (not fake AI response)
        mockMvc.perform(post("/api/chat")
                .session(elenaSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"message": "Can we try a breathing exercise?", "shareAssessmentContext": true, "saveHistory": false}
                    """))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("GROK_API_KEY")));

        // 8. Register User B and verify User B cannot access User A's assessment or journal
        MvcResult bobReg = mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Bob Stone",
                      "email": "bob.stone@example.com",
                      "password": "Password123",
                      "confirmPassword": "Password123"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn();

        MockHttpSession bobSession = (MockHttpSession) bobReg.getRequest().getSession(false);

        mockMvc.perform(get("/api/assessments/" + assessmentId).session(bobSession))
            .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/journal/" + journalId).session(bobSession).with(csrf()))
            .andExpect(status().isNotFound());

        // 9. Logout and invalid login check
        mockMvc.perform(post("/api/auth/logout").session(elenaSession).with(csrf()))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "elena@example.com", "password": "WrongPassword1"}
                    """))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "elena@example.com", "password": "Password123"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("elena@example.com"));
    }

    @Test
    void staticPagesProtectionMusicHistoryChatConsentAndProfileDeletion() throws Exception {
        // Public landing & auth pages load cleanly; protected pages redirect to login when unauthenticated
        mockMvc.perform(get("/index.html")).andExpect(status().isOk());
        mockMvc.perform(get("/login.html")).andExpect(status().isOk());
        mockMvc.perform(get("/register.html")).andExpect(status().isOk());
        mockMvc.perform(get("/css/styles.css")).andExpect(status().isOk());
        mockMvc.perform(get("/dashboard.html")
                .header("Accept", "text/html"))
            .andExpect(status().is3xxRedirection());

        // Register a fresh user
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Samira Patel",
                      "email": "samira@example.com",
                      "password": "Password123",
                      "confirmPassword": "Password123"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn();

        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        // Protected page loads when authenticated
        mockMvc.perform(get("/dashboard.html").session(session))
            .andExpect(status().isOk());

        // Submit assessment and verify history filtering & music recommendation matching
        mockMvc.perform(post("/api/assessments")
                .session(session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "answers": [
                        {"questionNumber": 1, "selectedOption": "C"},
                        {"questionNumber": 2, "selectedOption": "E"},
                        {"questionNumber": 3, "selectedOption": "C"},
                        {"questionNumber": 4, "selectedOption": "D"},
                        {"questionNumber": 5, "selectedOption": "D"}
                      ]
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.emotionCategory").value("STRESSED"));

        mockMvc.perform(get("/api/assessments/history?category=STRESSED").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].emotionCategory").value("STRESSED"));

        mockMvc.perform(get("/api/assessments/history?category=HAPPY").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(get("/api/music/recommendations").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.recommendedCategory").value("STRESS_RELIEF"))
            .andExpect(jsonPath("$.recommendations.length()").value(10));

        // Consent-based chat history persistence via safety guard response
        MvcResult chatRes = mockMvc.perform(post("/api/chat")
                .session(session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "message": "I feel like I want to end my life",
                      "shareAssessmentContext": false,
                      "saveHistory": true
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.historySaved").value(true))
            .andReturn();

        long sessionId = objectMapper.readTree(chatRes.getResponse().getContentAsString())
            .get("sessionId").asLong();

        mockMvc.perform(get("/api/chat/sessions/" + sessionId + "/messages").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));

        // Profile update & password change & account deletion
        mockMvc.perform(put("/api/profile")
                .session(session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fullName": "Samira P.", "email": "samira@example.com"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fullName").value("Samira P."));

        mockMvc.perform(put("/api/profile/password")
                .session(session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "currentPassword": "Password123",
                      "newPassword": "NewPassword456",
                      "confirmNewPassword": "NewPassword456"
                    }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/profile")
                .session(session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"currentPassword": "NewPassword456"}
                    """))
            .andExpect(status().isOk());

        // Account deleted -> cannot log in anymore
        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "samira@example.com", "password": "NewPassword456"}
                    """))
            .andExpect(status().isUnauthorized());
    }
}

package com.psyra.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Backend safety layer detecting imminent self-harm or crisis expressions independently of the AI provider.
 */
@Service
public class CrisisSafetyService {

    private static final List<Pattern> CRISIS_PATTERNS = List.of(
        Pattern.compile("\\b(kill\\s+myself|end\\s+my\\s+life|take\\s+my\\s+(own\\s+)?life|ending\\s+it\\s+all)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(commit\\s+suicide|suicidal|want\\s+to\\s+die|wish\\s+i\\s+were\\s+dead|better\\s+off\\s+dead)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(hurt\\s+myself|harm\\s+myself|self[\\s-]?harm|cut\\s+myself|overdose)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(no\\s+reason\\s+to\\s+live|don'?t\\s+want\\s+to\\s+live|can'?t\\s+go\\s+on)\\b", Pattern.CASE_INSENSITIVE)
    );

    public boolean isCrisisDetected(String message) {
        if (message == null || message.isBlank()) {
            return false;
        }
        for (Pattern pattern : CRISIS_PATTERNS) {
            if (pattern.matcher(message).find()) {
                return true;
            }
        }
        return false;
    }

    public String buildCrisisSupportMessage() {
        return """
            I hear how much pain you are carrying right now, and I'm really glad you reached out. Your safety matters, and you do not have to go through this alone.

            Because I am an AI wellness companion and cannot provide crisis intervention or emergency care, please connect right away with someone who can support you in person:
            - Call your local emergency services immediately (such as 911 in the US/Canada, 112 in the EU/India, or 999 in the UK) if you are in immediate danger.
            - Reach out to a trusted friend, family member, or healthcare professional right now and let them know you need support.
            - Free, confidential crisis helplines:
              * US & Canada: Call or text 988 (Suicide & Crisis Lifeline)
              * UK: Call 111 or Samaritans at 116 123
              * India: Tele-MANAS at 14416 / 1800-891-4416, or KIRAN at 1800-599-0019
              * International directory: https://findahelpline.com

            Please consider reaching out to one of these people or services right now. I am here to hold space, and real human support is available for you right away.""";
    }
}

package com.psyra.service;

import com.psyra.dto.UserPreferencesDto;
import com.psyra.entity.UserPreferences;
import com.psyra.exception.ResourceNotFoundException;
import com.psyra.repository.UserPreferencesRepository;
import com.psyra.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Manages persisted user preferences in MongoDB (theme, music preference, chosen wellness activities, and AI consent).
 */
@Service
public class PreferencesService {

    private final UserPreferencesRepository preferencesRepository;
    private final UserRepository userRepository;

    public PreferencesService(UserPreferencesRepository preferencesRepository, UserRepository userRepository) {
        this.preferencesRepository = preferencesRepository;
        this.userRepository = userRepository;
    }

    public UserPreferencesDto getPreferences(String userId) {
        UserPreferences pref = getOrCreatePreference(userId);
        return toDto(pref);
    }

    public UserPreferencesDto updatePreferences(String userId, UserPreferencesDto request) {
        UserPreferences pref = getOrCreatePreference(userId);

        if (request.theme() != null && !request.theme().isBlank()) {
            pref.setTheme(request.theme().trim().toLowerCase());
        }
        if (request.musicPreference() != null && !request.musicPreference().isBlank()) {
            pref.setMusicPreference(request.musicPreference().trim().toUpperCase());
        }
        if (request.preferredActivities() != null) {
            List<String> cleaned = request.preferredActivities().stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .limit(10)
                .toList();
            pref.setPreferredActivities(cleaned);
        }
        if (request.allowAssessmentContext() != null) {
            pref.setAllowAssessmentContext(request.allowAssessmentContext());
        }
        if (request.allowChatHistory() != null) {
            pref.setAllowChatHistory(request.allowChatHistory());
        }
        pref.setUpdatedAt(Instant.now());

        UserPreferences saved = preferencesRepository.save(pref);
        return toDto(saved);
    }

    private UserPreferences getOrCreatePreference(String userId) {
        return preferencesRepository.findByUserId(userId)
            .orElseGet(() -> {
                if (!userRepository.existsById(userId)) {
                    throw new ResourceNotFoundException("User account not found.");
                }
                UserPreferences pref = new UserPreferences();
                pref.setUserId(userId);
                pref.setUpdatedAt(Instant.now());
                return preferencesRepository.save(pref);
            });
    }

    private UserPreferencesDto toDto(UserPreferences pref) {
        return new UserPreferencesDto(
            pref.getTheme(),
            pref.getMusicPreference(),
            pref.getPreferredActivities() != null ? pref.getPreferredActivities() : List.of(),
            pref.isAllowAssessmentContext(),
            pref.isAllowChatHistory(),
            pref.getUpdatedAt()
        );
    }
}

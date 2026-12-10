package com.psyra.controller;

import com.psyra.dto.UserPreferencesDto;
import com.psyra.service.PreferencesService;
import com.psyra.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoints for reading and persisting user preferences.
 */
@RestController
@RequestMapping("/api/preferences")
public class PreferencesController {

    private final PreferencesService preferencesService;

    public PreferencesController(PreferencesService preferencesService) {
        this.preferencesService = preferencesService;
    }

    @GetMapping
    public ResponseEntity<UserPreferencesDto> getPreferences() {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(preferencesService.getPreferences(userId));
    }

    @PutMapping
    public ResponseEntity<UserPreferencesDto> updatePreferences(@Valid @RequestBody UserPreferencesDto request) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(preferencesService.updatePreferences(userId, request));
    }
}

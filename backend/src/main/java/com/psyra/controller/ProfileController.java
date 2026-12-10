package com.psyra.controller;

import com.psyra.dto.PasswordChangeRequest;
import com.psyra.dto.ProfileDto;
import com.psyra.dto.ProfileUpdateRequest;
import com.psyra.service.ProfileService;
import com.psyra.util.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for managing the authenticated user's profile, password, and account deletion.
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<ProfileDto> getProfile() {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(profileService.getProfile(userId));
    }

    @PutMapping
    public ResponseEntity<ProfileDto> updateProfile(
        @Valid @RequestBody ProfileUpdateRequest request,
        HttpServletRequest httpRequest,
        HttpServletResponse httpResponse
    ) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(profileService.updateProfile(userId, request, httpRequest, httpResponse));
    }

    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        profileService.changePassword(userId, request);
        return ResponseEntity.ok(Map.of("message", "Your password has been updated."));
    }

    @DeleteMapping
    public ResponseEntity<Map<String, String>> deleteAccount(
        @RequestBody Map<String, String> body,
        HttpServletRequest httpRequest,
        HttpServletResponse httpResponse
    ) {
        String userId = SecurityUtils.getCurrentUserId();
        String currentPassword = body != null ? body.get("currentPassword") : null;
        profileService.deleteAccount(userId, currentPassword, httpRequest, httpResponse);
        return ResponseEntity.ok(Map.of("message", "Your account and all personal records have been deleted."));
    }
}

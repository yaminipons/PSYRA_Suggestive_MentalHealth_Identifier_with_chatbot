package com.psyra.service;

import com.psyra.dto.PasswordChangeRequest;
import com.psyra.dto.ProfileDto;
import com.psyra.dto.ProfileUpdateRequest;
import com.psyra.entity.User;
import com.psyra.exception.BadRequestException;
import com.psyra.exception.DuplicateEmailException;
import com.psyra.exception.ResourceNotFoundException;
import com.psyra.repository.*;
import com.psyra.security.PsyraUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Manages authenticated user profile viewing, updates, password changes, and cascading MongoDB account deletion.
 */
@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final AssessmentRepository assessmentRepository;
    private final JournalEntryRepository journalRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextRepository securityContextRepository;

    public ProfileService(
        UserRepository userRepository,
        AssessmentRepository assessmentRepository,
        JournalEntryRepository journalRepository,
        UserPreferencesRepository preferencesRepository,
        ChatSessionRepository chatSessionRepository,
        ChatMessageRepository chatMessageRepository,
        PasswordEncoder passwordEncoder,
        SecurityContextRepository securityContextRepository
    ) {
        this.userRepository = userRepository;
        this.assessmentRepository = assessmentRepository;
        this.journalRepository = journalRepository;
        this.preferencesRepository = preferencesRepository;
        this.chatSessionRepository = chatSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityContextRepository = securityContextRepository;
    }

    public ProfileDto getProfile(String userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        int assessments = assessmentRepository.findByUserIdOrderByCreatedAtDesc(userId).size();
        int journals = journalRepository.findByUserId(userId, Sort.unsorted()).size();
        return toDto(user, assessments, journals);
    }

    public ProfileDto updateProfile(
        String userId,
        ProfileUpdateRequest request,
        HttpServletRequest httpRequest,
        HttpServletResponse httpResponse
    ) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        String newEmail = request.email().trim().toLowerCase();
        String newName = request.fullName().trim();

        if (!user.getEmail().equalsIgnoreCase(newEmail) && userRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new DuplicateEmailException("That email address is already registered to another account.");
        }

        user.setFullName(newName);
        user.setEmail(newEmail);
        user.setUpdatedAt(Instant.now());
        User saved = userRepository.save(user);

        // Refresh principal in session so updated name/email take effect immediately
        PsyraUserDetails updatedPrincipal = new PsyraUserDetails(saved);
        SecurityContext context = SecurityContextHolder.getContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
            updatedPrincipal, null, updatedPrincipal.getAuthorities()
        ));
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        int assessments = assessmentRepository.findByUserIdOrderByCreatedAtDesc(userId).size();
        int journals = journalRepository.findByUserId(userId, Sort.unsorted()).size();
        return toDto(saved, assessments, journals);
    }

    public void changePassword(String userId, PasswordChangeRequest request) {
        if (!request.newPassword().equals(request.confirmNewPassword())) {
            throw new BadRequestException("New password and confirmation do not match.");
        }
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BadRequestException("Your new password must be different from your current password.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
    }

    public void deleteAccount(String userId, String currentPassword, HttpServletRequest request, HttpServletResponse response) {
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new BadRequestException("Please enter your password to confirm account deletion.");
        }
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BadRequestException("Password is incorrect. Account was not deleted.");
        }

        // Remove all user-associated MongoDB documents cleanly
        chatMessageRepository.deleteByUserId(userId);
        chatSessionRepository.deleteByUserId(userId);
        journalRepository.deleteByUserId(userId);
        assessmentRepository.deleteByUserId(userId);
        preferencesRepository.deleteByUserId(userId);
        userRepository.delete(user);

        new SecurityContextLogoutHandler().logout(request, response, SecurityContextHolder.getContext().getAuthentication());
    }

    private ProfileDto toDto(User user, int assessments, int journals) {
        return new ProfileDto(
            user.getUserId(),
            user.getFullName(),
            user.getEmail(),
            user.getCreatedAt(),
            user.getUpdatedAt(),
            assessments,
            journals
        );
    }
}

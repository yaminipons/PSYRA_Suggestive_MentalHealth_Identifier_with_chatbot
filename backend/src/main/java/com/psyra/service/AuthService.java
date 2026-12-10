package com.psyra.service;

import com.psyra.dto.AuthStatusResponse;
import com.psyra.dto.LoginRequest;
import com.psyra.dto.RegisterRequest;
import com.psyra.dto.UserDto;
import com.psyra.entity.User;
import com.psyra.entity.UserPreferences;
import com.psyra.exception.BadRequestException;
import com.psyra.exception.DuplicateEmailException;
import com.psyra.repository.AssessmentRepository;
import com.psyra.repository.UserPreferencesRepository;
import com.psyra.repository.UserRepository;
import com.psyra.security.PsyraUserDetails;
import com.psyra.util.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Handles user registration, login, session persistence, and current session status using MongoDB.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final AssessmentRepository assessmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthService(
        UserRepository userRepository,
        UserPreferencesRepository preferencesRepository,
        AssessmentRepository assessmentRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        SecurityContextRepository securityContextRepository
    ) {
        this.userRepository = userRepository;
        this.preferencesRepository = preferencesRepository;
        this.assessmentRepository = assessmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    public UserDto register(RegisterRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String trimmedName = request.fullName().trim();

        if (!request.password().equals(request.confirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match.");
        }

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException("An account with this email address already exists.");
        }

        User user = new User();
        user.setFullName(trimmedName);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.password()));
        Instant now = Instant.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        User saved = userRepository.save(user);

        UserPreferences preferences = new UserPreferences();
        preferences.setUserId(saved.getUserId());
        preferences.setTheme("light");
        preferences.setMusicPreference("RELAXING");
        preferences.setUpdatedAt(now);
        preferencesRepository.save(preferences);

        authenticateSession(normalizedEmail, request.password(), httpRequest, httpResponse);

        return toUserDto(saved, preferences.getTheme());
    }

    public UserDto login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String normalizedEmail = request.email().trim().toLowerCase();
        Authentication authentication = authenticateSession(normalizedEmail, request.password(), httpRequest, httpResponse);
        PsyraUserDetails principal = (PsyraUserDetails) authentication.getPrincipal();

        User user = userRepository.findById(principal.getUserId())
            .orElseThrow(() -> new BadRequestException("Account could not be loaded."));
        String theme = preferencesRepository.findByUserId(user.getUserId())
            .map(UserPreferences::getTheme)
            .orElse("light");

        return toUserDto(user, theme);
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        new SecurityContextLogoutHandler().logout(request, response, auth);
    }

    public AuthStatusResponse getCurrentStatus() {
        PsyraUserDetails details = SecurityUtils.getCurrentUserDetailsOrNull();
        if (details == null) {
            return new AuthStatusResponse(false, null, false);
        }

        User user = userRepository.findById(details.getUserId()).orElse(null);
        if (user == null) {
            return new AuthStatusResponse(false, null, false);
        }

        String theme = preferencesRepository.findByUserId(user.getUserId())
            .map(UserPreferences::getTheme)
            .orElse("light");
        boolean hasAssessment = assessmentRepository.findTopByUserIdOrderByCreatedAtDesc(user.getUserId()).isPresent();

        return new AuthStatusResponse(true, toUserDto(user, theme), hasAssessment);
    }

    private Authentication authenticateSession(
        String email,
        String rawPassword,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        UsernamePasswordAuthenticationToken token = UsernamePasswordAuthenticationToken.unauthenticated(email, rawPassword);
        Authentication authentication = authenticationManager.authenticate(token);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return authentication;
    }

    private UserDto toUserDto(User user, String theme) {
        return new UserDto(
            user.getUserId(),
            user.getFullName(),
            user.getEmail(),
            user.getCreatedAt(),
            theme
        );
    }
}

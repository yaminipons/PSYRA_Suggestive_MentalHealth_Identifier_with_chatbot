package com.psyra.util;

import com.psyra.security.PsyraUserDetails;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helper for safely retrieving the currently authenticated PSYRA user ID.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof PsyraUserDetails details)) {
            throw new AuthenticationCredentialsNotFoundException("User is not authenticated.");
        }
        return details.getUserId();
    }

    public static PsyraUserDetails getCurrentUserDetailsOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof PsyraUserDetails details) {
            return details;
        }
        return null;
    }
}

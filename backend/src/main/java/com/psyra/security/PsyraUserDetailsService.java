package com.psyra.security;

import com.psyra.entity.User;
import com.psyra.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads PSYRA user accounts by email for Spring Security authentication.
 */
@Service
public class PsyraUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public PsyraUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalized)
            .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password."));
        return new PsyraUserDetails(user);
    }
}

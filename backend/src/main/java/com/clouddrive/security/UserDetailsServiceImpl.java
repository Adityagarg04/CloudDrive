package com.clouddrive.security;

import com.clouddrive.entity.User;
import com.clouddrive.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * UserDetailsServiceImpl — Bridges Spring Security and our UserRepository.
 *
 * Spring Security does not know about our User entity or UserRepository.
 * It communicates through the UserDetailsService interface. When Spring
 * Security needs to verify a user (during JWT authentication), it calls
 * loadUserByUsername(email), which we implement here to load from our DB.
 *
 * -------------------------------------------------------------------
 * Import Naming Note
 * -------------------------------------------------------------------
 * Two "User" types exist in this class:
 *
 *   com.clouddrive.entity.User  → our JPA entity (loaded from DB)
 *   org.springframework.security.core.userdetails.User  → Spring Security's
 *       built-in UserDetails implementation
 *
 * To avoid import conflicts, we import only our entity User and reference
 * Spring Security's User class by its fully qualified name below.
 *
 * -------------------------------------------------------------------
 * CloudDrive MVP — No Roles
 * -------------------------------------------------------------------
 * This MVP does not implement role-based access control (RBAC).
 * Every authenticated user has the same access level.
 * Roles/authorities are set to an empty list.
 *
 * When roles are added in the future (e.g., ROLE_ADMIN, ROLE_USER),
 * only this method needs to change — the rest of the security
 * infrastructure already handles authorities automatically.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Load a user by their email address for Spring Security authentication.
     *
     * Spring Security calls this during JWT filter validation
     * (JwtAuthenticationFilter → userDetailsService.loadUserByUsername(email)).
     *
     * @param email the email extracted from the JWT token's subject claim
     * @return a Spring Security UserDetails object containing the email,
     *         BCrypt-hashed password, and empty authority list
     * @throws UsernameNotFoundException if no user with that email exists
     *         (Note: Spring Security catches this and returns 401 via
     *          the configured AuthenticationEntryPoint)
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.debug("User not found for email: {}", email);
                    return new UsernameNotFoundException("User not found: " + email);
                });

        /*
         * Build Spring Security's UserDetails using the fully qualified class name
         * to avoid import conflict with com.clouddrive.entity.User.
         *
         * username  → email (our login identifier)
         * password  → BCrypt hash from the database (User.getPassword())
         * authorities → empty list (no roles in MVP)
         *
         * The password field is used by Spring Security's DaoAuthenticationProvider
         * to verify credentials. JwtAuthenticationFilter does NOT use it —
         * it only loads UserDetails to set the SecurityContext.
         */
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .authorities(List.of())
                .build();
    }
}

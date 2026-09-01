package com.clouddrive.service;

import com.clouddrive.dto.auth.AuthResponse;
import com.clouddrive.dto.auth.LoginRequest;
import com.clouddrive.dto.auth.RegisterRequest;
import com.clouddrive.entity.User;
import com.clouddrive.exception.InvalidCredentialsException;
import com.clouddrive.repository.UserRepository;
import com.clouddrive.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AuthService — Business logic for user registration and login.
 *
 * This is the only class that handles credential validation, user creation,
 * and token issuance. Controllers delegate directly to these two methods.
 *
 * -------------------------------------------------------------------
 * Register
 * -------------------------------------------------------------------
 * 1. Check if the email is already taken — reject with 400 if so.
 * 2. BCrypt-hash the plain-text password — NEVER store it plain.
 * 3. Save the new User to the database.
 * 4. Generate a JWT token for the new user.
 * 5. Return AuthResponse (token + safe user info).
 *
 * -------------------------------------------------------------------
 * Login
 * -------------------------------------------------------------------
 * 1. Find the user by email — if not found, return 401.
 * 2. Verify the plain-text password against the BCrypt hash — 401 if wrong.
 * 3. Check that the account is active — 401 if disabled.
 *
 * SECURITY RULE: Steps 1 and 2 return the SAME error message
 * ("Invalid email or password"). This prevents user enumeration attacks —
 * an attacker cannot tell whether an email is registered by reading the error.
 *
 * 4. Generate a JWT token for the authenticated user.
 * 5. Return AuthResponse (token + safe user info).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService      jwtService;

    // -------------------------------------------------------------------
    // Register
    // -------------------------------------------------------------------

    /**
     * Register a new user account.
     *
     * @param request validated RegisterRequest (firstName, lastName, email, password)
     * @return AuthResponse containing a JWT token and the new user's basic info
     * @throws RuntimeException (400) if the email is already registered
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {

        // Step 1: Reject duplicate emails before hitting the DB UNIQUE constraint
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("An account with this email address already exists.");
        }

        // Step 2: Build the User entity — BCrypt-hash the password immediately
        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .build();
        // Note: storageUsed and isActive use @Builder.Default values (0L and true)

        // Step 3: Persist the new user
        userRepository.save(user);
        log.info("New user registered: {}", user.getEmail());

        // Step 4 & 5: Issue a JWT and return the response
        return buildAuthResponse(user);
    }

    // -------------------------------------------------------------------
    // Login
    // -------------------------------------------------------------------

    /**
     * Authenticate an existing user.
     *
     * @param request validated LoginRequest (email, password)
     * @return AuthResponse containing a JWT token and the user's basic info
     * @throws InvalidCredentialsException (401) for wrong email, wrong password,
     *                                     or disabled account
     */
    public AuthResponse login(LoginRequest request) {

        // Step 1: Find user by email — same error as wrong password (prevents enumeration)
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        // Step 2: Verify the plain-text password against the stored BCrypt hash
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.debug("Password mismatch for email: {}", request.getEmail());
            throw new InvalidCredentialsException("Invalid email or password");
        }

        // Step 3: Check account status
        if (Boolean.FALSE.equals(user.getIsActive())) {
            log.warn("Login attempt on disabled account: {}", request.getEmail());
            throw new InvalidCredentialsException("This account has been disabled. Please contact support.");
        }

        log.info("User logged in: {}", user.getEmail());

        // Step 4 & 5: Issue a JWT and return the response
        return buildAuthResponse(user);
    }

    // -------------------------------------------------------------------
    // Private helper
    // -------------------------------------------------------------------

    /**
     * Build the AuthResponse DTO from a User entity and a freshly generated JWT.
     *
     * Centralised here so register() and login() both produce the same shape.
     * Never includes the passwordHash or internal DB IDs.
     */
    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user.getEmail());
        return AuthResponse.builder()
                .token(token)
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .build();
    }
}

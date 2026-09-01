package com.clouddrive.controller;

import com.clouddrive.dto.auth.AuthResponse;
import com.clouddrive.dto.auth.LoginRequest;
import com.clouddrive.dto.auth.RegisterRequest;
import com.clouddrive.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AuthController — Exposes the authentication REST API.
 *
 * Two public endpoints:
 *   POST /api/auth/register → create a new account, receive JWT
 *   POST /api/auth/login    → verify credentials, receive JWT
 *
 * Both endpoints are whitelisted in SecurityConfig (.permitAll())
 * so they are reachable without a JWT token.
 *
 * -------------------------------------------------------------------
 * @Valid — Bean Validation
 * -------------------------------------------------------------------
 * @Valid triggers validation on the incoming request body BEFORE
 * AuthService is called. If any constraint fails (e.g., blank email,
 * password too short), Spring throws MethodArgumentNotValidException,
 * which GlobalExceptionHandler converts to a structured 400 response.
 *
 * AuthService only receives clean, validated input.
 *
 * -------------------------------------------------------------------
 * HTTP Status Codes
 * -------------------------------------------------------------------
 *   POST /register → 201 Created (a new resource was created)
 *   POST /login    → 200 OK      (existing resource accessed)
 *
 * Error cases are handled by GlobalExceptionHandler:
 *   400 Bad Request  — validation failure or duplicate email
 *   401 Unauthorized — wrong email or password
 *   500 Server Error — unexpected error
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Register a new CloudDrive account.
     *
     * Request body (JSON):
     *   {
     *     "firstName": "Aditya",
     *     "lastName":  "Garg",
     *     "email":     "aditya@example.com",
     *     "password":  "securepassword123"
     *   }
     *
     * Success response (201 Created):
     *   {
     *     "token":     "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
     *     "email":     "aditya@example.com",
     *     "firstName": "Aditya",
     *     "lastName":  "Garg"
     *   }
     *
     * Error responses:
     *   400 — missing/invalid field (validation)
     *   400 — email already registered
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Authenticate an existing CloudDrive account.
     *
     * Request body (JSON):
     *   {
     *     "email":    "aditya@example.com",
     *     "password": "securepassword123"
     *   }
     *
     * Success response (200 OK):
     *   {
     *     "token":     "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
     *     "email":     "aditya@example.com",
     *     "firstName": "Aditya",
     *     "lastName":  "Garg"
     *   }
     *
     * Error responses:
     *   400 — missing/invalid field (validation)
     *   401 — wrong email or password (message is intentionally vague)
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
}

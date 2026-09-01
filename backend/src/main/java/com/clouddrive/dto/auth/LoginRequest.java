package com.clouddrive.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * LoginRequest — Incoming payload for POST /api/auth/login.
 *
 * Intentionally minimal. Only email and password are needed.
 * Bean Validation ensures neither field is blank before AuthService runs.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    /**
     * The user's registered email address.
     * Used as the unique login identifier.
     */
    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;

    /**
     * The user's plain-text password.
     * Compared against the stored BCrypt hash in AuthService.
     * Never logged or stored as plain text.
     */
    @NotBlank(message = "Password is required")
    private String password;
}

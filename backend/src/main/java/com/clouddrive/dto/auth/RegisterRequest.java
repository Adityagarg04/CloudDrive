package com.clouddrive.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * RegisterRequest — Incoming payload for POST /api/auth/register.
 *
 * @Data        generates getters, setters, toString, equals, hashCode.
 *              Safe to use on DTOs (unlike JPA entities where it causes issues).
 * @Valid on the controller method triggers Bean Validation on every field
 *              below before the request ever reaches AuthService.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    /**
     * User's first name.
     * @NotBlank rejects null, empty string, and whitespace-only strings.
     */
    @NotBlank(message = "First name is required")
    private String firstName;

    /**
     * User's last name.
     */
    @NotBlank(message = "Last name is required")
    private String lastName;

    /**
     * Email used as the unique login identifier.
     * @Email checks RFC-compliant email format.
     * @NotBlank ensures it is not missing entirely.
     */
    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;

    /**
     * Plain-text password supplied by the user.
     * This field is NEVER stored — AuthService BCrypt-hashes it before saving.
     * Minimum 8 characters enforced here; additional complexity rules
     * (uppercase, symbols) can be added later without a schema change.
     */
    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;
}

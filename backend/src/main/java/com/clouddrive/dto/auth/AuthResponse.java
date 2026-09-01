package com.clouddrive.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AuthResponse — Outgoing payload after a successful register or login.
 *
 * Returned to the client after POST /api/auth/register (201 Created)
 * and POST /api/auth/login (200 OK).
 *
 * Security rules:
 *   - The JWT token is included so the client can make authenticated requests.
 *   - passwordHash is NEVER included — it is an internal field only.
 *   - Internal database IDs are not exposed to the client.
 *   - Only display-safe user information is returned.
 *
 * The client stores the token (typically in memory or localStorage) and
 * sends it as "Authorization: Bearer <token>" on every subsequent request.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    /**
     * The signed JWT token.
     * Valid for the duration configured in jwt.expiration.ms (default 24 hours).
     * The client must include this in the Authorization header for all
     * protected API requests.
     */
    private String token;

    /**
     * The authenticated user's email address.
     * Returned so the frontend can display it without an extra API call.
     */
    private String email;

    /**
     * The authenticated user's first name.
     * Used for personalised UI display (e.g., "Welcome back, Aditya").
     */
    private String firstName;

    /**
     * The authenticated user's last name.
     */
    private String lastName;
}

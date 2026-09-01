package com.clouddrive.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JwtService — Creates and validates JSON Web Tokens.
 *
 * Single responsibility: everything JWT-related is here.
 * No other class in the application deals with JWT internals directly.
 *
 * -------------------------------------------------------------------
 * JWT Structure
 * -------------------------------------------------------------------
 * A JWT has three Base64-encoded parts separated by dots:
 *
 *   HEADER.PAYLOAD.SIGNATURE
 *
 *   Header:    { "alg": "HS256", "typ": "JWT" }
 *   Payload:   { "sub": "user@example.com",
 *                "iat": 1725000000,
 *                "exp": 1725086400 }
 *   Signature: HMAC-SHA256(base64(header) + "." + base64(payload), secret)
 *
 * The server verifies the signature on every request. If the token was
 * tampered with (e.g., email changed in the payload), the signature
 * no longer matches and the token is rejected.
 *
 * -------------------------------------------------------------------
 * JJWT 0.12.x API
 * -------------------------------------------------------------------
 * This uses JJWT 0.12.5 which changed the API compared to 0.11.x:
 *   Old: Jwts.parserBuilder().build().parseClaimsJws(token)
 *   New: Jwts.parser().verifyWith(key).build().parseSignedClaims(token)
 *
 * -------------------------------------------------------------------
 * Secret Key
 * -------------------------------------------------------------------
 * The JWT_SECRET environment variable is injected via @Value.
 * It must be at least 32 characters (256 bits) for HMAC-SHA256.
 * Set it in your .env file: JWT_SECRET=<strong-random-string>
 * Generate one with: openssl rand -base64 64
 */
@Slf4j
@Service
public class JwtService {

    /**
     * The signing secret, injected from the JWT_SECRET environment variable.
     * Must be at least 32 characters for HMAC-SHA256.
     * Never hardcoded — always loaded from environment.
     */
    @Value("${jwt.secret}")
    private String secret;

    /**
     * Token validity duration in milliseconds.
     * Default: 86400000 = 24 hours (configurable via jwt.expiration.ms).
     */
    @Value("${jwt.expiration.ms:86400000}")
    private long expirationMs;

    // -------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------

    /**
     * Generate a signed JWT token for the given email address.
     *
     * Called after successful login and registration.
     * The email is stored as the token's subject (sub claim).
     *
     * @param email the authenticated user's email — stored as JWT subject
     * @return a compact, signed JWT string ready to send to the client
     */
    public String generateToken(String email) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(email)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Extract the email (subject) from a JWT token.
     *
     * Called by JwtAuthenticationFilter after validating the token.
     *
     * @param token a raw JWT string (without the "Bearer " prefix)
     * @return the email stored in the token's subject claim
     * @throws JwtException if the token is invalid or expired
     */
    public String extractEmail(String token) {
        return parseClaims(token).getSubject();
    }

    /**
     * Validate a JWT token.
     *
     * Returns true if the token is structurally valid, correctly signed,
     * and not expired. Returns false for any other case.
     *
     * Deliberately does NOT throw — callers (JwtAuthenticationFilter)
     * just check the boolean and let Spring Security handle 401 responses.
     *
     * @param token a raw JWT string (without the "Bearer " prefix)
     * @return true if valid and not expired; false otherwise
     */
    public boolean isTokenValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("JWT validation failed: {}", e.getMessage());
            return false;
        }
    }

    // -------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------

    /**
     * Parse and verify the JWT token, returning its claims payload.
     *
     * JJWT 0.12.x API:
     *   parser()           → creates a JwtParserBuilder
     *   verifyWith(key)    → sets the key used to verify the HMAC signature
     *   build()            → creates the immutable JwtParser
     *   parseSignedClaims  → parses and verifies; throws on any failure
     *   getPayload()       → returns the Claims (subject, iat, exp, etc.)
     *
     * @param token the raw JWT string
     * @return the verified Claims object
     * @throws JwtException if the token is invalid, tampered, or expired
     */
    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Build the HMAC-SHA256 SecretKey from the configured secret string.
     *
     * Keys.hmacShaKeyFor() converts the raw bytes into a type-safe SecretKey
     * that JJWT uses for both signing (generateToken) and verification (parseClaims).
     *
     * Using StandardCharsets.UTF_8 ensures consistent byte encoding across
     * all operating systems regardless of the platform's default charset.
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}

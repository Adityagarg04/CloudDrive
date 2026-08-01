package com.clouddrive.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * SharedLink — Maps to the "shared_links" table.
 *
 * Represents a public sharing link for a specific file.
 * When a user shares a file, a SharedLink row is created containing
 * a random token. Anyone with that token can download the file,
 * even without a CloudDrive account.
 *
 * -------------------------------------------------------------------
 * How Token-Based Sharing Works
 * -------------------------------------------------------------------
 * 1. User clicks "Share" on a file in the UI
 * 2. SharedLinkService generates a random 64-char hex token:
 *       UUID.randomUUID().toString().replace("-", "")
 *       + UUID.randomUUID().toString().replace("-", "")
 *       → 64 characters, 256 bits of randomness
 * 3. A SharedLink row is saved: token="a7f3...", file_id=42
 * 4. The share URL is returned to the user:
 *       https://yourdomain.com/share/a7f3c2d8e91b04567abc...
 * 5. Recipient opens URL → calls GET /api/files/shared/{token}
 * 6. Service: SharedLinkRepository.findByToken(token) → row found
 * 7. Service: check if link is expired
 * 8. If valid → generate pre-signed S3 URL → return → file downloads
 *
 * -------------------------------------------------------------------
 * Why Token, Not Full URL
 * -------------------------------------------------------------------
 * Storing only the token (not the full URL) means:
 *   - Domain changes don't invalidate existing links. The URL is
 *     reconstructed at runtime: baseUrl + "/share/" + token.
 *   - The UNIQUE index on "token" (64 chars) is efficient.
 *   - Separation of concerns: DB stores identity (token), application
 *     decides format (URL).
 *
 * -------------------------------------------------------------------
 * Expiry Logic
 * -------------------------------------------------------------------
 * expiresAt = NULL  → link never expires (permanent share)
 * expiresAt = date  → link expires at that moment
 *
 * Check in SharedLinkService:
 *   if (link.getExpiresAt() != null
 *       && link.getExpiresAt().isBefore(LocalDateTime.now())) {
 *       throw new LinkExpiredException("This share link has expired");
 *   }
 *
 * -------------------------------------------------------------------
 * createdBy vs file.user
 * -------------------------------------------------------------------
 * createdBy tracks WHO created the share link — not necessarily who
 * owns the file. In the current MVP both will be the same user.
 * In future admin roles, an admin could share any user's file.
 * Keeping them separate preserves this flexibility without refactoring.
 *
 * -------------------------------------------------------------------
 * Extends BaseEntity
 * -------------------------------------------------------------------
 * Inherits: Long id, LocalDateTime createdAt, LocalDateTime updatedAt
 * SharedLinks are never modified after creation (token and expiry
 * don't change), so updatedAt will equal createdAt — harmless.
 * The inherited createdAt serves as the "link created at" timestamp.
 */
@Entity
@Table(name = "shared_links")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SharedLink extends BaseEntity {

    /**
     * The file this link gives access to.
     *
     * @ManyToOne — many share links can exist for the same file
     *              (e.g., one link that expires in 7 days, one permanent link).
     * fetch = LAZY — the File is not loaded unless explicitly accessed.
     * nullable = false — a share link must always reference a specific file.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", nullable = false)
    private File file;

    /**
     * The secret random token that makes the share URL unique and unguessable.
     *
     * Format: two UUIDs concatenated without dashes → 64 hex characters
     * Example: "a7f3c2d8e91b045670bc123def456789ab12cd34ef56789012345678"
     *
     * Security: 256 bits of randomness.
     *   - There are 2^256 possible tokens.
     *   - Even at 1 trillion guesses per second, brute-forcing one would
     *     take longer than the age of the observable universe.
     *   - Generated using SecureRandom (via UUID) — NOT Math.random().
     *
     * unique = true  → two SharedLinks cannot share the same token.
     *                  Ensures every share URL is globally unique.
     * updatable = false → the token is set once and never changed.
     *                     Changing a token would break all existing shared URLs.
     * length = 64    → exactly fits our two-UUID format.
     */
    @Column(nullable = false, unique = true, length = 64, updatable = false)
    private String token;

    /**
     * When this share link expires. NULL means it never expires.
     *
     * Examples:
     *   null               → permanent link (e.g., for public resources)
     *   LocalDateTime.now()
     *     .plusDays(7)     → expires in 7 days (default in MVP)
     *   LocalDateTime.now()
     *     .plusHours(1)    → one-time short-lived link
     *
     * The SharedLinkService checks this before every download attempt.
     * Expired links are rejected with a 410 GONE response.
     *
     * No @Column(nullable = false) → this column IS nullable.
     */
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    /**
     * The user who created this share link.
     *
     * Tracked separately from file.user for auditability.
     * In the MVP, createdBy == file.user (same person).
     * Future admin roles: an admin may share another user's file.
     *
     * @ManyToOne — one user can create many share links.
     * nullable = false — every share link must have a creator.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;
}

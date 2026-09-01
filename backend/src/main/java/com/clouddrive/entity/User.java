package com.clouddrive.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * User — Maps to the "users" table.
 *
 * Represents a registered CloudDrive account. Every file, folder,
 * shared link, and activity log in the system belongs to a User.
 *
 * -------------------------------------------------------------------
 * Why NOT @Data?
 * -------------------------------------------------------------------
 * Lombok's @Data generates equals() and hashCode() from ALL fields.
 * For JPA entities this causes two serious bugs:
 *
 *   1. N+1 Query Bug:
 *      If User had lazy-loaded collections (e.g., List<File> files),
 *      calling user.hashCode() would trigger Hibernate to load ALL
 *      files from the database just to compute a hash. Putting a User
 *      in a HashMap or HashSet would silently cause hundreds of queries.
 *
 *   2. StackOverflowError:
 *      @Data generates toString() that calls toString() on all fields.
 *      If User → File → User (bidirectional), this creates infinite
 *      recursion and crashes the JVM.
 *
 * Safe Lombok combo for JPA entities:
 *   @Getter + @Setter       → accessor methods only
 *   @NoArgsConstructor      → required by JPA spec (Hibernate needs it)
 *   @AllArgsConstructor     → convenient for testing and @Builder
 *   @Builder                → fluent object construction
 *
 * -------------------------------------------------------------------
 * Extends BaseEntity
 * -------------------------------------------------------------------
 * Inherits:  Long id           (PK, AUTO_INCREMENT)
 *            LocalDateTime createdAt  (@CreatedDate)
 *            LocalDateTime updatedAt  (@LastModifiedDate)
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    /**
     * The user's first name — shown in the UI (e.g., "Welcome back, Aditya").
     *
     * Maps to the first_name column (renamed from name in V7 migration).
     * length = 100 → VARCHAR(100); sufficient for all real-world first names.
     */
    @Column(nullable = false, length = 100)
    private String firstName;

    /**
     * The user's last name — used alongside firstName for full display.
     *
     * length = 100 → VARCHAR(100); matches first_name length.
     */
    @Column(nullable = false, length = 100)
    private String lastName;

    /**
     * The user's email address — used as the login identifier.
     *
     * unique = true → MySQL adds a UNIQUE constraint on this column.
     *                 Duplicate emails are rejected at the DB level,
     *                 even if application code misses the check.
     * length = 150  → RFC 5321 allows up to 254 chars for an email.
     *                 150 covers virtually all real-world emails and
     *                 still allows MySQL to index the column efficiently.
     */
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /**
     * BCrypt hash of the user's password.
     *
     * CRITICAL: We NEVER store plaintext passwords.
     * BCrypt always produces a 60-character string, but we use 255
     * to be safe if the hashing algorithm changes in the future.
     *
     * The actual BCrypt encoding happens in UserService (Phase 4)
     * using Spring Security's PasswordEncoder.
     */
    @Column(nullable = false, length = 255)
    private String password;

    /**
     * Total bytes the user has uploaded to S3.
     *
     * MVP behaviour: displayed in the UI (e.g., "2.4 GB used").
     * Future enhancement: enforced as a quota (e.g., 5 GB limit).
     *
     * @Builder.Default ensures that when you use the Lombok builder
     * (User.builder().name("Alice").email("a@b.com").build()),
     * storageUsed defaults to 0L instead of null.
     * Without @Builder.Default, all builder fields start as null
     * regardless of the field initialiser written below.
     */
    @Column(nullable = false)
    @Builder.Default
    private Long storageUsed = 0L;

    /**
     * Whether the account is enabled.
     *
     * true  = active, can log in
     * false = disabled (e.g., banned or self-deactivated)
     *
     * We NEVER delete user rows — we soft-disable them with isActive=false.
     * This preserves audit trails and prevents orphaned file records.
     *
     * @Builder.Default → defaults to true for new users via the builder.
     */
    @Column(nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}

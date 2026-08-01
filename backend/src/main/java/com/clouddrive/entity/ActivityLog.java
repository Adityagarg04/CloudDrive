package com.clouddrive.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * ActivityLog — Maps to the "activity_logs" table.
 *
 * An immutable audit record of every meaningful action taken by a user.
 * Once written, a log entry is NEVER modified or deleted.
 *
 * -------------------------------------------------------------------
 * Why ActivityLog Does NOT Extend BaseEntity
 * -------------------------------------------------------------------
 * BaseEntity provides: id, createdAt, updatedAt.
 *
 * ActivityLog rows are written once and never updated.
 * An updatedAt column on an immutable record is semantically wrong —
 * it would always equal createdAt, suggesting the record changed when
 * it never did. Including it would mislead anyone reading the data.
 *
 * Instead, ActivityLog manages only the fields it needs:
 *   - id         (its own @Id + @GeneratedValue)
 *   - createdAt  (its own @CreatedDate — the "when did this happen?" timestamp)
 *   No updatedAt.
 *
 * @EntityListeners(AuditingEntityListener.class) is applied directly
 * here (not inherited from BaseEntity) so Spring still auto-populates
 * createdAt on INSERT.
 *
 * -------------------------------------------------------------------
 * Immutability in Practice
 * -------------------------------------------------------------------
 * The ActivityLogRepository has NO save(existing), update, or delete
 * methods for existing rows. Service classes only ever call:
 *   activityLogRepository.save(newLog)   ← INSERT only
 *   activityLogRepository.findBy...()    ← SELECT only
 *
 * -------------------------------------------------------------------
 * Resource Snapshot Fields (resourceType, resourceId, resourceName)
 * -------------------------------------------------------------------
 * These capture a snapshot of the affected resource AT THE TIME of
 * the action:
 *
 *   resourceType  → "FILE", "FOLDER", "LINK", or "AUTH"
 *   resourceId    → the database ID of the affected row (nullable for AUTH)
 *   resourceName  → a snapshot of the name at that moment
 *
 * Why snapshot the name?
 * Files can be renamed and deleted. If we only stored resourceId, a log
 * entry "you deleted resource #42" becomes meaningless after that file
 * is gone. Storing resourceName = "Project Report.pdf" preserves context
 * permanently, regardless of future renames or deletions.
 *
 * -------------------------------------------------------------------
 * EnumType.STRING vs ORDINAL
 * -------------------------------------------------------------------
 * See ActionType.java for a full explanation.
 * Short version: STRING is safe to evolve; ORDINAL silently corrupts
 * data when enum values are added in the middle.
 */
@Entity
@Table(name = "activity_logs")
@EntityListeners(AuditingEntityListener.class) // for @CreatedDate — NOT inherited from BaseEntity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityLog {

    /**
     * Primary key — same pattern as BaseEntity but declared here directly.
     * BIGINT / Long — never use Integer for PKs (overflows at ~2 billion rows).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * The user who performed the action.
     *
     * @ManyToOne — one user can have many log entries.
     * fetch = LAZY — we rarely need the full User when reading logs.
     * nullable = false — every log entry must be tied to a user.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * What the user did — from the ActionType enum.
     *
     * @Enumerated(EnumType.STRING) — stores "UPLOAD", "LOGIN", etc.
     * as a VARCHAR. NEVER use ORDINAL (see ActionType.java Javadoc).
     *
     * length = 50 — longest ActionType name is "CREATE_FOLDER" (13 chars).
     * 50 gives comfortable room for future action names.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ActionType action;

    /**
     * The category of the resource that was affected.
     * Values: "FILE", "FOLDER", "LINK", "AUTH"
     *
     * Stored as a plain String (not an enum) for flexibility — adding
     * a new resource type in the future requires no schema migration.
     *
     * Nullable for AUTH events (LOGIN/LOGOUT have no specific resource).
     */
    @Column(name = "resource_type", length = 50)
    private String resourceType;

    /**
     * The database ID of the affected resource.
     *
     * Example: if action = UPLOAD and a new File row with id=42 was created,
     * then resourceId = 42.
     *
     * Nullable for AUTH events (no specific file or folder is affected).
     *
     * Note: this is stored as a snapshot reference, not a foreign key.
     * We do NOT use @ManyToOne here because:
     *   1. The referenced entity type varies (File or Folder or SharedLink)
     *   2. The resource may be deleted later; we want the log to survive
     */
    @Column(name = "resource_id")
    private Long resourceId;

    /**
     * A snapshot of the resource's name at the time the action occurred.
     *
     * Example: resourceName = "Project Report.pdf" for a DELETE_FILE action.
     *
     * This is critical for auditability: even after the file is permanently
     * deleted, the log still reads "you deleted 'Project Report.pdf'".
     * Without this snapshot, the log would only show a now-meaningless ID.
     *
     * Nullable — not all actions have a meaningful name snapshot
     * (e.g., LOGIN events don't need a resource name).
     */
    @Column(name = "resource_name", length = 255)
    private String resourceName;

    /**
     * The IP address of the client at the time of the action.
     *
     * Captured from HttpServletRequest in the service layer.
     * Primarily useful for LOGIN/LOGOUT events to detect suspicious
     * logins from unexpected locations.
     *
     * length = 45 — covers full IPv6 addresses.
     *   IPv4 max: "255.255.255.255"         = 15 chars
     *   IPv6 max: "2001:0db8:85a3::8a2e:..."= 39 chars
     *   IPv6 mapped IPv4: "::ffff:192.0.2.1" = 45 chars (true maximum)
     *
     * Nullable — some internal or background actions have no IP.
     */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    /**
     * When this log entry was recorded.
     *
     * @CreatedDate — Spring automatically sets this to now() on INSERT.
     * updatable = false — the timestamp of an event must never be changed.
     * nullable = false — every log must have a timestamp.
     *
     * This is the ONLY timestamp on ActivityLog (no updatedAt).
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}

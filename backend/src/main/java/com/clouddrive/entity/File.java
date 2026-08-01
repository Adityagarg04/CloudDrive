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
 * File — Maps to the "files" table.
 *
 * Represents a file that a user has uploaded to CloudDrive.
 * The actual file content lives in AWS S3; this entity stores only metadata
 * and a reference (s3Key) to locate the object in S3.
 *
 * -------------------------------------------------------------------
 * Class Name Warning
 * -------------------------------------------------------------------
 * This class is named "File" which is the same as java.io.File.
 * They are in different packages and do NOT conflict as long as
 * java.io.File is never imported here.
 * Full class name: com.clouddrive.entity.File
 *
 * -------------------------------------------------------------------
 * Soft Delete Pattern
 * -------------------------------------------------------------------
 * We NEVER run DELETE FROM files WHERE id = ?
 * Instead, when a user "deletes" a file, we set:
 *   isDeleted  = true
 *   deletedAt  = current timestamp
 *
 * The row stays in the database. It becomes invisible to normal queries
 * because every repository method that reads "active" files uses:
 *   findBy...AndIsDeletedFalse(...)
 *
 * Benefits:
 *   1. Restore from trash — flip isDeleted = false to undelete
 *   2. S3 cleanup decoupling — permanently delete the S3 object later
 *      (e.g., a background job runs 30 days after deletedAt)
 *   3. Audit trail — we always know what was deleted and when
 *   4. Referential integrity — SharedLink rows referencing this file
 *      are not orphaned by a hard delete
 *
 * -------------------------------------------------------------------
 * S3 Key Design
 * -------------------------------------------------------------------
 * Format: {userId}/{uuid}/{originalFilename}
 * Example: "42/a3b4c5d6-e7f8-9012-abcd-ef1234567890/resume.pdf"
 *
 * Stored because:
 *   - UUID ensures uniqueness even if two users upload "resume.pdf"
 *   - Cannot be reconstructed after generation (random UUID)
 *   - Required for ALL S3 operations: download, delete, pre-signed URL
 *
 * The s3Key is generated in FileService at upload time and never changed.
 *
 * -------------------------------------------------------------------
 * isStarred — Pre-Added for Favorites Feature
 * -------------------------------------------------------------------
 * Approved Phase 1 adjustment #8: "Favorites (Starred Files)" feature
 * will be added after the MVP. The column is created now so that when
 * Phase 4+ implements it, no schema migration is needed.
 */
@Entity
@Table(name = "files")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class File extends BaseEntity {

    /**
     * The filename shown to the user in the UI.
     * Example: "Project Report Q4 2024.pdf"
     *
     * This is what the user uploaded. It can contain spaces and
     * special characters — we sanitise it in FileService before
     * using it as part of the S3 key.
     *
     * NOT unique — two users (or the same user) can have files with
     * the same name. Uniqueness is guaranteed by the UUID in s3Key.
     */
    @Column(nullable = false, length = 255)
    private String originalName;

    /**
     * The AWS S3 object key — the unique identifier within the S3 bucket.
     * Format: "{userId}/{uuid}/{sanitisedFilename}"
     * Example: "42/a3b4c5d6-e7f8-9012-abcd-ef1234567890/project_report.pdf"
     *
     * unique = true  → no two File rows can reference the same S3 object.
     *                  If a row had the same s3Key as another, deleting one
     *                  would delete the other user's object — catastrophic.
     * length = 512   → allows long filenames. S3 keys can be up to 1024
     *                  chars but our format is bounded by userId + UUID + name.
     * updatable = false → the S3 key is set at upload time and never changed.
     *                     Renaming a file changes originalName, not s3Key.
     */
    @Column(nullable = false, unique = true, length = 512, updatable = false)
    private String s3Key;

    /**
     * File size in bytes.
     *
     * Used to:
     *   1. Display human-readable size in the UI (e.g., "2.4 MB")
     *   2. Update user.storageUsed when files are added or removed
     *   3. Future: enforce storage quotas
     *
     * Long (BIGINT) is required — an int (32-bit) overflows at ~2 GB.
     * A single 4K video file can exceed 2 GB; always use Long for file sizes.
     */
    @Column(nullable = false)
    private Long size;

    /**
     * MIME type of the file (also called Content-Type).
     * Examples: "image/png", "application/pdf", "video/mp4"
     *
     * Used for:
     *   1. Setting the Content-Type header when serving downloads
     *   2. File type validation in FileService (Phase 4)
     *   3. Rendering appropriate icons in the UI
     *
     * Detected by FileService during upload using Apache Tika or
     * the multipart request's content type.
     * length = 127 — the longest real MIME type is ~70 chars;
     * 127 gives comfortable headroom.
     */
    @Column(nullable = false, length = 127)
    private String mimeType;

    /**
     * The folder this file is stored in.
     *
     * NULL means the file is at the root level (not inside any folder).
     * Non-null means the file is inside that specific folder.
     *
     * @ManyToOne — many files can be in one folder.
     * fetch = LAZY — Hibernate does not load the Folder unless you call
     *                file.getFolder(). Avoids an automatic JOIN on every
     *                file query.
     * No nullable = false — this column IS nullable (root-level files).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id") // nullable by default
    private Folder folder;

    /**
     * The user who owns this file.
     *
     * nullable = false — every file must have an owner. A file without
     * an owner is an orphaned record and should never exist.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * Soft delete flag. true = file is in the Trash.
     *
     * Set to true when user "deletes" a file.
     * Set back to false if user restores it.
     * @Builder.Default → starts as false for new files via the builder.
     *
     * See class Javadoc for full explanation of the soft delete pattern.
     */
    @Column(nullable = false)
    @Builder.Default
    private Boolean isDeleted = false;

    /**
     * The exact timestamp when the file was soft-deleted.
     *
     * NULL when isDeleted = false (file is active).
     * Set when isDeleted is set to true.
     *
     * Used by background cleanup jobs to permanently delete
     * S3 objects after a configurable grace period.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    /**
     * Whether the user has starred (favourited) this file.
     *
     * false by default. Users can toggle this to quickly access
     * important files from the Starred view.
     *
     * This column is pre-added per approved Phase 1 adjustment #8:
     * "Add a Favorites (Starred Files) feature after the MVP."
     * The UI and service logic for starring are implemented in Phase 4+.
     * The column exists now so no schema migration is needed later.
     *
     * @Builder.Default → starts as false for new files via the builder.
     */
    @Column(nullable = false)
    @Builder.Default
    private Boolean isStarred = false;
}

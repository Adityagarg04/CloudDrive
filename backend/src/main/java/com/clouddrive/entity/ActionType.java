package com.clouddrive.entity;

/**
 * ActionType — Enumeration of all auditable actions in CloudDrive.
 *
 * Used by ActivityLog to describe what event occurred.
 *
 * -------------------------------------------------------------------
 * Storage: EnumType.STRING (not ORDINAL)
 * -------------------------------------------------------------------
 * ORDINAL stores the enum's position index (0, 1, 2...).
 * If a new value is inserted anywhere except the END, all subsequent
 * indexes shift — silently corrupting every historical log row.
 *
 * STRING stores the literal name ("LOGIN", "UPLOAD", etc.).
 * Adding, reordering, or renaming enum values never affects existing
 * database rows. The column is also self-documenting — a DBA reading
 * the table can immediately understand the data without a code lookup.
 *
 * -------------------------------------------------------------------
 * Grouping
 * -------------------------------------------------------------------
 * Actions are grouped by domain for clarity. Comments mark each group.
 * New actions should be added to the appropriate group.
 */
public enum ActionType {

    // ------------------------------------------------------------------
    // Authentication Events
    // ------------------------------------------------------------------

    /** User successfully authenticated and received a JWT token. */
    LOGIN,

    /** User logged out (JWT invalidation handled client-side in MVP). */
    LOGOUT,


    // ------------------------------------------------------------------
    // File Events
    // ------------------------------------------------------------------

    /** User uploaded a new file to CloudDrive (metadata saved + S3 upload). */
    UPLOAD,

    /** User downloaded a file (via direct download or pre-signed S3 URL). */
    DOWNLOAD,

    /** User soft-deleted a file (isDeleted = true, file moved to Trash). */
    DELETE_FILE,

    /** User restored a file from Trash (isDeleted = false). */
    RESTORE_FILE,

    /** User renamed a file (originalName changed; s3Key unchanged). */
    RENAME_FILE,

    /** User moved a file to a different folder. */
    MOVE_FILE,

    /** User starred (favourited) a file (isStarred = true). */
    STAR_FILE,

    /** User removed the star from a file (isStarred = false). */
    UNSTAR_FILE,


    // ------------------------------------------------------------------
    // Folder Events
    // ------------------------------------------------------------------

    /** User created a new folder. */
    CREATE_FOLDER,

    /** User renamed a folder. */
    RENAME_FOLDER,

    /** User deleted a folder (and all its contents recursively). */
    DELETE_FOLDER,


    // ------------------------------------------------------------------
    // Sharing Events
    // ------------------------------------------------------------------

    /** User created a public share link for a file. */
    SHARE_FILE,

    /** User deleted (revoked) a share link for a file. */
    UNSHARE_FILE
}

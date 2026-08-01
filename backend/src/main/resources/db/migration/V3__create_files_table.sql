-- =============================================================
-- V3 — Create files table
-- =============================================================
-- Maps to: com.clouddrive.entity.File
--
-- Design decisions:
--   - s3_key is UNIQUE: two File rows must NEVER share the same S3 key.
--     Sharing a key would mean deleting one user's object also deletes
--     another user's file — catastrophic data loss.
--   - folder_id is NULLABLE → NULL = file is at the root level
--   - Soft delete: is_deleted + deleted_at (see entity Javadoc)
--   - is_starred pre-added for the Favorites feature (Phase 4+)
--   - size stores bytes (BIGINT required — INT overflows at ~2 GB)
--   - Three indexes cover the most frequent query patterns:
--       1. Listing files in a folder (user + folder + not deleted)
--       2. Listing root files      (user + folder IS NULL + not deleted)
--       3. Trash view              (user + is deleted)
--       All three are covered by idx_files_user_folder_deleted.
-- =============================================================

CREATE TABLE files (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    original_name VARCHAR(255) NOT NULL,      -- user-facing display name
    s3_key        VARCHAR(512) NOT NULL,       -- AWS S3 object key (immutable after upload)
    size          BIGINT       NOT NULL,       -- file size in bytes
    mime_type     VARCHAR(127) NOT NULL,       -- e.g. "image/png", "application/pdf"
    folder_id     BIGINT       NULL,           -- NULL = root level
    user_id       BIGINT       NOT NULL,
    is_deleted    BOOLEAN      NOT NULL DEFAULT FALSE,  -- soft delete flag
    deleted_at    DATETIME(6)  NULL,           -- set when is_deleted = TRUE
    is_starred    BOOLEAN      NOT NULL DEFAULT FALSE,  -- Favorites (Phase 4+)
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,

    PRIMARY KEY (id),

    -- Globally unique S3 object key: prevents two rows from pointing
    -- to the same S3 object (which would cause data loss on deletion).
    CONSTRAINT uk_files_s3_key UNIQUE (s3_key),

    -- A file lives inside a folder.
    -- ON DELETE RESTRICT → FolderService must move/delete files before
    -- deleting the parent folder. Prevents orphaned file records.
    CONSTRAINT fk_files_folder
        FOREIGN KEY (folder_id) REFERENCES folders (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_files_user
        FOREIGN KEY (user_id) REFERENCES users (id)

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='File metadata; actual content stored in AWS S3 via s3_key';

-- Index for the three most common file queries:
--   1. "Show files in this folder"  → user_id + folder_id + is_deleted
--   2. "Show root-level files"      → user_id + folder_id IS NULL + is_deleted
--   3. "Show trash"                 → user_id + is_deleted = TRUE
-- A single composite index on (user_id, folder_id, is_deleted) covers all three.
CREATE INDEX idx_files_user_folder_deleted
    ON files (user_id, folder_id, is_deleted);

-- Separate index for starred + is_deleted query (Favorites view).
-- user_id alone is already the leading column of the above index,
-- but is_starred is not in it — a separate index avoids a full scan.
CREATE INDEX idx_files_user_starred
    ON files (user_id, is_starred, is_deleted);

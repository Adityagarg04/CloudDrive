-- =============================================================
-- V4 — Create shared_links table
-- =============================================================
-- Maps to: com.clouddrive.entity.SharedLink
--
-- Design decisions:
--   - token is UNIQUE: two links cannot share the same token.
--     This column is the most-queried in this table (every public
--     file access does a findByToken lookup), so the UNIQUE constraint
--     also serves as the performance index.
--   - expires_at is NULLABLE → NULL = link never expires
--   - created_by is a separate FK from file.user_id:
--     tracks WHO created the share, not just who owns the file.
--   - ON DELETE CASCADE on file_id → when a file is permanently
--     deleted, all its share links are automatically removed.
--     We never want orphaned share links pointing to deleted files.
-- =============================================================

CREATE TABLE shared_links (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    file_id    BIGINT      NOT NULL,
    token      VARCHAR(64) NOT NULL,      -- random 64-char hex; immutable after creation
    expires_at DATETIME(6) NULL,          -- NULL = permanent link; non-null = expires at
    created_by BIGINT      NOT NULL,      -- user who created the share
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),

    -- The UNIQUE constraint on token also creates a B-tree index,
    -- making findByToken() an efficient single-row lookup.
    CONSTRAINT uk_shared_links_token UNIQUE (token),

    -- When a file is permanently deleted, cascade-delete all its share
    -- links. This ensures no "ghost" tokens remain for deleted files.
    CONSTRAINT fk_shared_links_file
        FOREIGN KEY (file_id) REFERENCES files (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_shared_links_created_by
        FOREIGN KEY (created_by) REFERENCES users (id)

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Public share tokens for individual files; token is the share URL key';

-- =============================================================
-- V2 — Create folders table
-- =============================================================
-- Maps to: com.clouddrive.entity.Folder
--
-- Design decisions:
--   - parent_id is NULLABLE → NULL means root-level folder (no parent)
--   - Self-referencing FK (parent_id → folders.id) creates the tree
--   - depth stores the nesting level (0 = root, max 9 = 10th level)
--     This avoids O(n) tree traversal on every insert.
--     FolderService checks: if parent.depth >= 9 → reject
--   - Composite index on (user_id, parent_id) speeds up the two most
--     common queries:
--       findByUserAndParentIsNull  → WHERE user_id=? AND parent_id IS NULL
--       findByUserAndParent        → WHERE user_id=? AND parent_id=?
-- =============================================================

CREATE TABLE folders (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(255) NOT NULL,
    user_id    BIGINT       NOT NULL,
    parent_id  BIGINT       NULL,            -- NULL = root-level folder
    depth      INTEGER      NOT NULL DEFAULT 0,  -- 0-based; max 9 (10 levels)
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,

    PRIMARY KEY (id),

    -- Every folder belongs to one user.
    CONSTRAINT fk_folders_user
        FOREIGN KEY (user_id) REFERENCES users (id),

    -- Self-referencing FK: a folder's parent is another folder.
    -- ON DELETE RESTRICT → prevents deleting a folder that still has
    -- children. FolderService must delete children first (bottom-up).
    CONSTRAINT fk_folders_parent
        FOREIGN KEY (parent_id) REFERENCES folders (id)
        ON DELETE RESTRICT

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Directory tree structure; self-referencing via parent_id';

-- Composite index: makes both "list root folders" and
-- "list sub-folders of a parent" queries hit an index instead of
-- doing a full table scan.
CREATE INDEX idx_folders_user_parent
    ON folders (user_id, parent_id);

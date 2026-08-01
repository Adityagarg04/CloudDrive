-- =============================================================
-- V5 — Create activity_logs table
-- =============================================================
-- Maps to: com.clouddrive.entity.ActivityLog
--
-- Design decisions:
--   - This table is APPEND-ONLY. Rows are INSERTed and never
--     UPDATEd or DELETEd. This matches the immutable ActivityLog entity.
--   - action is VARCHAR(50), not a MySQL ENUM. Using VARCHAR means:
--       * Adding new action types never requires ALTER TABLE
--       * A DBA can read the data without consulting application code
--   - resource_id is NOT a foreign key — by design:
--       * The referenced resource (file/folder) may be deleted later
--       * We want the log to survive after the resource is gone
--       * If it were a real FK, deleting a file would fail until all
--         its log entries were deleted first
--   - resource_name stores a snapshot of the name at time of action
--     (see ActivityLog entity Javadoc for why this matters)
--   - No updated_at column: immutable records don't have "last updated"
--   - ip_address VARCHAR(45): covers full IPv6 addresses
--   - Composite index on (user_id, created_at) is used by both:
--       findByUserOrderByCreatedAtDesc
--       findByUserAndActionOrderByCreatedAtDesc
-- =============================================================

CREATE TABLE activity_logs (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    user_id       BIGINT       NOT NULL,
    action        VARCHAR(50)  NOT NULL,       -- ActionType enum name: UPLOAD, LOGIN, etc.
    resource_type VARCHAR(50)  NULL,           -- FILE, FOLDER, LINK, or AUTH
    resource_id   BIGINT       NULL,           -- ID of the affected resource (snapshot, not FK)
    resource_name VARCHAR(255) NULL,           -- name snapshot at time of action
    ip_address    VARCHAR(45)  NULL,           -- client IP (supports full IPv6)
    created_at    DATETIME(6)  NOT NULL,       -- when the action occurred (immutable)
    -- NO updated_at: logs are written once and never modified

    PRIMARY KEY (id),

    CONSTRAINT fk_activity_logs_user
        FOREIGN KEY (user_id) REFERENCES users (id)

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Immutable audit trail of all user actions; append-only, never updated';

-- Composite index on (user_id, created_at) supports:
--   "Get all logs for a user, newest first" → user_id + ORDER BY created_at DESC
--   "Get filtered logs for a user"          → user_id + action + ORDER BY created_at DESC
-- MySQL can use this index for range scans ordered by created_at
-- because user_id is the leading column (equality filter first).
CREATE INDEX idx_activity_logs_user_created
    ON activity_logs (user_id, created_at DESC);

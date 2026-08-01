-- =============================================================
-- V1 — Create users table
-- =============================================================
-- Maps to: com.clouddrive.entity.User
--
-- This is the root table. Every other table references users.id.
-- It must be created first.
--
-- Design decisions:
--   - email is UNIQUE at the DB level (not just application level)
--     so even if application code has a bug, duplicate emails
--     cannot enter the database.
--   - storage_used tracks bytes consumed (display in MVP, enforce later)
--   - is_active allows soft-disabling accounts without deleting rows,
--     preserving all FK relationships and audit trails
--   - DATETIME(6) = microsecond precision, matches LocalDateTime in
--     Hibernate 6 / Spring Boot 3
-- =============================================================

CREATE TABLE users (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(100) NOT NULL,
    email        VARCHAR(150) NOT NULL,
    password     VARCHAR(255) NOT NULL,      -- BCrypt hash, never plaintext
    storage_used BIGINT       NOT NULL DEFAULT 0,  -- bytes; display in MVP
    is_active    BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,

    PRIMARY KEY (id),

    -- Unique constraint on email: enforces "one account per email"
    -- at the database level, independent of application logic.
    CONSTRAINT uk_users_email UNIQUE (email)

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Registered CloudDrive user accounts';

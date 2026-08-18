-- =============================================================
-- V6 — Rename s3_key to storage_path in the files table
-- =============================================================
--
-- WHY THIS MIGRATION EXISTS
-- ---------------------------------------------------------------
-- The original V3 migration created a column named "s3_key",
-- which embeds an AWS S3 storage assumption into the database schema.
--
-- The MVP now uses a StorageService abstraction with LocalStorageService
-- as the current implementation. To keep the schema provider-agnostic,
-- the column is renamed to "storage_path".
--
-- "storage_path" accurately describes the column's purpose regardless
-- of which storage backend is active:
--   Local filesystem : "42/a3b4c5d6-resume.pdf"
--   AWS S3 key       : "42/a3b4c5d6-resume.pdf"  ← same format!
--   Google Cloud     : "gs://bucket/42/a3b4c5d6-resume.pdf"
--
-- WHY NOT EDIT V3 INSTEAD
-- ---------------------------------------------------------------
-- V3 has already been applied to the database. Flyway stores a
-- checksum of every applied migration in the flyway_schema_history
-- table. Modifying V3 would cause a checksum mismatch on the next
-- startup, and Flyway would refuse to start the application:
--   "ERROR: Validate failed: Migration checksum mismatch for version 3"
--
-- Applied migrations are immutable historical records.
-- New schema changes always go into a new migration (this file).
--
-- WHAT THIS MIGRATION DOES
-- ---------------------------------------------------------------
-- Step 1: Rename the column   s3_key        → storage_path
-- Step 2: Rename the index    uk_files_s3_key → uk_files_storage_path
--
-- All existing data, NOT NULL constraint, and UNIQUE constraint
-- are fully preserved — only the names change.
--
-- MySQL VERSION NOTE
-- ---------------------------------------------------------------
-- RENAME COLUMN syntax requires MySQL 8.0+.
-- RENAME INDEX  syntax requires MySQL 5.7+.
-- Both are satisfied by our Docker MySQL 8 setup.
-- =============================================================

-- Step 1: Rename the column (preserves all data, NOT NULL, UNIQUE)
ALTER TABLE files
    RENAME COLUMN s3_key TO storage_path;

-- Step 2: Rename the unique index to match the new column name.
-- The index was created in V3 as "uk_files_s3_key".
-- Renaming it keeps the schema self-documenting and avoids confusion
-- when a DBA inspects indexes and sees "uk_files_s3_key" on a column
-- called "storage_path".
ALTER TABLE files
    RENAME INDEX uk_files_s3_key TO uk_files_storage_path;

-- ===========================================
-- V7: Update users table — split name into first_name and last_name
-- ===========================================
-- WHY THIS MIGRATION EXISTS:
--   The Phase 3 users table was created with a single 'name' column.
--   Phase 4 Authentication DTOs (RegisterRequest, AuthResponse) use
--   separate firstName and lastName fields to match the signup form
--   and to display names individually in the UI.
--
--   This migration renames 'name' to 'first_name' and adds 'last_name'
--   without any data loss. Existing rows get last_name = '' (empty string
--   default), which is safe and can be cleaned up later.
--
-- HOW FLYWAY HANDLES THIS:
--   Flyway tracks applied migrations in the flyway_schema_history table.
--   V1–V6 are already applied. Flyway applies V7 on the next startup.
--   V7 is immutable once applied — never edit this file after running it.
--
-- NOTE ON H2 TESTS:
--   The test profile uses H2 with spring.flyway.enabled=false and
--   spring.jpa.hibernate.ddl-auto=create-drop. H2 regenerates the
--   schema directly from @Entity annotations, so this migration does
--   NOT run in tests — the updated User entity handles the test schema.
-- ===========================================

ALTER TABLE users
    CHANGE COLUMN name       first_name  VARCHAR(100) NOT NULL,
    ADD   COLUMN last_name               VARCHAR(100) NOT NULL DEFAULT '' AFTER first_name;

-- Remove the default after migration so application code is always explicit.
-- (The DEFAULT '' was only needed to handle pre-existing rows.)
ALTER TABLE users
    ALTER COLUMN last_name DROP DEFAULT;

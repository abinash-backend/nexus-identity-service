-- V2__migrate_user_id_to_uuid.sql
-- Migration: Convert user ID type from BIGINT to UUID
-- Description: Adds UUID extension, creates temporary UUID columns, migrates data, 
--             drops old BIGINT columns, and renames new UUID columns to original names.
-- Backward Compatibility: All existing refresh tokens will be invalidated 
--                        (expected behavior - users must re-login)
-- Rollback: Automatic via Flyway transaction rollback on any error

-- ============================================================================
-- Step 1: Enable UUID extension (idempotent - safe to run multiple times)
-- ============================================================================
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================================================
-- Step 2: Add temporary UUID columns for intermediate storage
-- ============================================================================
-- These columns will hold the new UUID values before we drop the old BIGINT columns
ALTER TABLE users ADD COLUMN id_uuid UUID;
ALTER TABLE refresh_tokens ADD COLUMN user_id_uuid UUID;

-- ============================================================================
-- Step 3: Populate UUID columns with deterministic UUIDs
-- ============================================================================
-- For users: Generate deterministic UUID based on email
-- This ensures consistency if migration needs to retry
-- UUID namespace approach: com.nexus.identity.user.<email>
UPDATE users
SET id_uuid = uuid_generate_v5(
    uuid_nil(),
    'com.nexus.identity.user.' || email
)
WHERE id_uuid IS NULL;

-- For refresh_tokens: Map to corresponding user's new UUID
UPDATE refresh_tokens
SET user_id_uuid = users.id_uuid
FROM users
WHERE refresh_tokens.user_id = users.id
AND refresh_tokens.user_id_uuid IS NULL;

-- ============================================================================
-- Step 4: Data Integrity Validation (before destructive operations)
-- ============================================================================
DO $$
DECLARE
    orphaned_count INTEGER;
    null_user_count INTEGER;
    null_token_count INTEGER;
    total_users INTEGER;
    total_tokens INTEGER;
BEGIN
    -- Count total records
    SELECT COUNT(*) INTO total_users FROM users;
    SELECT COUNT(*) INTO total_tokens FROM refresh_tokens;

    -- Check for orphaned refresh tokens (user_id_uuid doesn't exist in users.id_uuid)
    SELECT COUNT(*) INTO orphaned_count
    FROM refresh_tokens
    WHERE user_id_uuid IS NOT NULL
    AND NOT EXISTS (SELECT 1 FROM users WHERE id_uuid = refresh_tokens.user_id_uuid);
    
    IF orphaned_count > 0 THEN
        RAISE EXCEPTION 'Migration validation failed: Found % orphaned refresh tokens', orphaned_count;
    END IF;

    -- Check for NULL UUIDs in users table
    SELECT COUNT(*) INTO null_user_count
    FROM users
    WHERE id_uuid IS NULL;
    
    IF null_user_count > 0 THEN
        RAISE EXCEPTION 'Migration validation failed: Found % NULL UUIDs in users table', null_user_count;
    END IF;

    -- Check for NULL user_id_uuid in refresh_tokens (should be 0 if table is empty, or all mapped)
    SELECT COUNT(*) INTO null_token_count
    FROM refresh_tokens
    WHERE user_id_uuid IS NULL;
    
    IF null_token_count > 0 AND total_tokens > 0 THEN
        RAISE EXCEPTION 'Migration validation failed: Found % NULL user_id_uuid in refresh_tokens', null_token_count;
    END IF;

    -- Log successful validation
    RAISE NOTICE 'Validation passed: % users, % refresh tokens, % orphaned',
                 total_users, total_tokens, orphaned_count;
END $$;

-- ============================================================================
-- Step 5: Drop old foreign key constraint (required before column change)
-- ============================================================================
ALTER TABLE refresh_tokens
DROP CONSTRAINT fk_refresh_token_user;

-- ============================================================================
-- Step 6: Drop old BIGINT columns
-- ============================================================================
-- Note: CASCADE drops columns that depend on these (but shouldn't be any)
ALTER TABLE users DROP COLUMN id CASCADE;
ALTER TABLE refresh_tokens DROP COLUMN user_id;

-- ============================================================================
-- Step 7: Rename temporary UUID columns to original names
-- ============================================================================
ALTER TABLE users RENAME COLUMN id_uuid TO id;
ALTER TABLE refresh_tokens RENAME COLUMN user_id_uuid TO user_id;

-- ============================================================================
-- Step 8: Add primary key constraint on users (id is now UUID)
-- ============================================================================
ALTER TABLE users ADD PRIMARY KEY (id);

-- ============================================================================
-- Step 9: Recreate foreign key constraint on refresh_tokens
-- ============================================================================
ALTER TABLE refresh_tokens
ADD CONSTRAINT fk_refresh_token_user
FOREIGN KEY (user_id)
REFERENCES users(id)
ON DELETE CASCADE;

-- ============================================================================
-- Step 10: Verify migration success (informational)
-- ============================================================================
DO $$
DECLARE
    user_count INTEGER;
    token_count INTEGER;
    orphaned_count INTEGER;
    max_user_id_length INTEGER;
BEGIN
    -- Count final records
    SELECT COUNT(*) INTO user_count FROM users;
    SELECT COUNT(*) INTO token_count FROM refresh_tokens;
    
    -- Count orphaned tokens after migration
    SELECT COUNT(*) INTO orphaned_count
    FROM refresh_tokens rt
    WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.id = rt.user_id);
    
    -- Verify UUID format by checking character length
    SELECT MAX(LENGTH(CAST(id AS TEXT))) INTO max_user_id_length
    FROM users;

    RAISE NOTICE '========== MIGRATION SUCCESS ==========';
    RAISE NOTICE 'Users migrated: %', user_count;
    RAISE NOTICE 'Refresh tokens updated: %', token_count;
    RAISE NOTICE 'Orphaned tokens found: %', orphaned_count;
    RAISE NOTICE 'Max UUID length: %', max_user_id_length;
    RAISE NOTICE 'Expected UUID format: 36 characters (e.g., 550e8400-e29b-41d4-a716-446655440000)';
    RAISE NOTICE '=======================================';
END $$;

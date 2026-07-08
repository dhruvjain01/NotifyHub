-- Add owner_id column to applications table for user-level multi-tenancy
ALTER TABLE applications ADD COLUMN IF NOT EXISTS owner_id UUID;

-- Backfill: assign existing applications to the first admin user (if any)
UPDATE applications
SET owner_id = (SELECT id FROM users ORDER BY created_at ASC LIMIT 1)
WHERE owner_id IS NULL;

-- Make owner_id NOT NULL after backfill
ALTER TABLE applications ALTER COLUMN owner_id SET NOT NULL;

-- Add foreign key constraint
ALTER TABLE applications ADD CONSTRAINT fk_applications_owner
    FOREIGN KEY (owner_id) REFERENCES users(id);

-- Index for efficient owner-scoped queries
CREATE INDEX IF NOT EXISTS idx_applications_owner_id ON applications(owner_id);

-- Composite index for listing non-deleted apps by owner
CREATE INDEX IF NOT EXISTS idx_applications_owner_status ON applications(owner_id, status);

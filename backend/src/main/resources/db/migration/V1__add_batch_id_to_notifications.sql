-- Add batch_id column to notifications table for batch notification grouping
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS batch_id UUID;

-- Partial index on batch_id for efficient batch status lookups (only indexes non-null values)
CREATE INDEX IF NOT EXISTS idx_notifications_batch_id ON notifications(batch_id) WHERE batch_id IS NOT NULL;

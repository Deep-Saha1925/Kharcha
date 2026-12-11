ALTER TABLE expenses
    ADD COLUMN categorization_status   VARCHAR(20) NOT NULL DEFAULT 'NOT_NEEDED',
    ADD COLUMN categorization_attempts INT         NOT NULL DEFAULT 0;

-- Partial index: only PENDING rows are indexed, so the sweeper's lookup stays tiny
-- no matter how many millions of finished expenses exist.
CREATE INDEX idx_expenses_pending ON expenses (created_at)
    WHERE categorization_status = 'PENDING';
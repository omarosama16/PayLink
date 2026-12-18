ALTER TABLE notifications ALTER COLUMN next_attempt_at DROP NOT NULL;

ALTER TABLE payments ADD COLUMN IF NOT EXISTS next_retry_at TIMESTAMPTZ;

ALTER TABLE reconciliation_payment_outcomes
    ALTER COLUMN payment_reference TYPE VARCHAR(150);

ALTER TABLE payments
    ADD COLUMN account_reference VARCHAR(150) NOT NULL DEFAULT 'UNKNOWN',
    ADD COLUMN account_fields JSONB NOT NULL DEFAULT '{}'::jsonb;

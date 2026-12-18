ALTER TABLE bill_inquiries
    ADD COLUMN account_fields JSONB NOT NULL DEFAULT '{}'::jsonb;


ALTER TABLE bill_inquiries
    ADD COLUMN payment_attempt_key VARCHAR(150) UNIQUE;


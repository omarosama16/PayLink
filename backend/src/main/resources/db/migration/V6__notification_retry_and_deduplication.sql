ALTER TABLE notifications
    ADD COLUMN next_attempt_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN failure_reason VARCHAR(500),
    ADD COLUMN provider_message_id VARCHAR(150);

UPDATE notifications SET next_attempt_at = created_at WHERE next_attempt_at IS NULL;
ALTER TABLE notifications ALTER COLUMN next_attempt_at SET NOT NULL;

CREATE INDEX idx_notifications_retry_due ON notifications(status, next_attempt_at);
CREATE UNIQUE INDEX uq_notifications_payment_channel_template ON notifications(payment_id, channel, template);

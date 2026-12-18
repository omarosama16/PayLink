CREATE TABLE reconciliation_payment_outcomes (
    payment_reference VARCHAR(64) PRIMARY KEY,
    payment_state VARCHAR(32) NOT NULL,
    outcome_reason TEXT,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_reconciliation_payment_outcomes_occurred_at
    ON reconciliation_payment_outcomes (occurred_at);

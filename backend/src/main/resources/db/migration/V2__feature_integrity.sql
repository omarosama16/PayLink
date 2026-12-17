-- Keep one commission ledger movement per payment even when callbacks are delivered more than once.
CREATE UNIQUE INDEX IF NOT EXISTS uq_commission_reference ON ledger_entries(reference) WHERE type = 'COMMISSION';

-- Validate dynamic service amount bounds at the database boundary.
ALTER TABLE services ADD CONSTRAINT services_amount_bounds_check CHECK (min_amount >= 0 AND max_amount >= min_amount);

-- Avoid duplicate service definitions for the same biller and service name.
CREATE UNIQUE INDEX IF NOT EXISTS uq_services_biller_name ON services(biller_id, lower(name));

CREATE TABLE IF NOT EXISTS biller_callback_receipts (
    id UUID PRIMARY KEY,
    biller_code VARCHAR(50) NOT NULL,
    payment_reference VARCHAR(150) NOT NULL,
    state VARCHAR(30) NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_biller_callback_receipt UNIQUE (biller_code, payment_reference, state)
);

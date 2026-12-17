CREATE TABLE refunds (
    id UUID PRIMARY KEY,
    payment_id UUID NOT NULL UNIQUE REFERENCES payments(id),
    customer_id UUID NOT NULL REFERENCES customers(id),
    status VARCHAR(20) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    reviewed_by UUID,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMPTZ,
    CONSTRAINT refunds_status_check CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'COMPLETED'))
);

CREATE INDEX idx_refunds_customer_id ON refunds(customer_id);

ALTER TABLE payments ADD COLUMN outcome_reason VARCHAR(500);

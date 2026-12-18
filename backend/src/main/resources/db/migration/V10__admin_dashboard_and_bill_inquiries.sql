CREATE TABLE bill_inquiries (
    id UUID PRIMARY KEY,
    service_id UUID NOT NULL REFERENCES services(id),
    bill_reference VARCHAR(150) NOT NULL,
    account_reference VARCHAR(150) NOT NULL,
    customer_name VARCHAR(150),
    amount NUMERIC(19,2) NOT NULL,
    fee NUMERIC(19,2) NOT NULL,
    total_amount NUMERIC(19,2) NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    requested_by VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_bill_inquiries_created_at ON bill_inquiries(created_at DESC);
CREATE INDEX idx_bill_inquiries_service_id ON bill_inquiries(service_id);


CREATE TABLE customers (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(30) UNIQUE NOT NULL,
    verification_level VARCHAR(20) NOT NULL,
    blocked BOOLEAN NOT NULL DEFAULT FALSE,
    blocked_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE agents (
    customer_id UUID PRIMARY KEY REFERENCES customers(id),
    terminal_id VARCHAR(100) UNIQUE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE wallets (
    id UUID PRIMARY KEY,
    customer_id UUID UNIQUE NOT NULL REFERENCES customers(id),
    currency VARCHAR(3) NOT NULL DEFAULT 'EGP',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE billers (
    id UUID PRIMARY KEY,
    code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(150) NOT NULL,
    protocol VARCHAR(50) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE services (
    id UUID PRIMARY KEY,
    biller_id UUID NOT NULL REFERENCES billers(id),
    name VARCHAR(150) NOT NULL,
    category VARCHAR(30) NOT NULL,
    required_fields JSONB NOT NULL DEFAULT '[]'::jsonb,
    min_amount NUMERIC(19,2) NOT NULL,
    max_amount NUMERIC(19,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE payments (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES customers(id),
    wallet_id UUID NOT NULL REFERENCES wallets(id),
    service_id UUID NOT NULL REFERENCES services(id),
    agent_id UUID REFERENCES agents(customer_id),
    reference VARCHAR(150) UNIQUE NOT NULL,
    idempotency_key VARCHAR(150) UNIQUE NOT NULL,
    amount NUMERIC(19,2) NOT NULL,
    fee NUMERIC(19,2) NOT NULL,
    total_amount NUMERIC(19,2) NOT NULL,
    current_state VARCHAR(30) NOT NULL,
    retry_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY,
    wallet_id UUID NOT NULL REFERENCES wallets(id),
    payment_id UUID REFERENCES payments(id),
    type VARCHAR(20) NOT NULL,
    amount NUMERIC(19,2) NOT NULL,
    reference VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE payment_transitions (
    id UUID PRIMARY KEY,
    payment_id UUID NOT NULL REFERENCES payments(id),
    from_state VARCHAR(30) NOT NULL,
    to_state VARCHAR(30) NOT NULL,
    event VARCHAR(100) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE fee_and_limit_config (
    id UUID PRIMARY KEY,
    basic_daily_limit NUMERIC(19,2) NOT NULL,
    verified_daily_limit NUMERIC(19,2) NOT NULL,
    min_single_payment_amount NUMERIC(19,2) NOT NULL,
    max_single_payment_amount NUMERIC(19,2) NOT NULL,
    commission_rate NUMERIC(5,4) NOT NULL,
    velocity_payment_threshold INTEGER NOT NULL,
    velocity_window_seconds INTEGER NOT NULL,
    velocity_block_minutes INTEGER NOT NULL,
    promotion_biller_code VARCHAR(50),
    active_promotion_start TIMESTAMPTZ,
    active_promotion_end TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE fee_rules (
    id UUID PRIMARY KEY,
    config_id UUID NOT NULL REFERENCES fee_and_limit_config(id),
    strategy_type VARCHAR(30) NOT NULL,
    biller_code VARCHAR(50),
    service_category VARCHAR(30),
    parameters JSONB NOT NULL DEFAULT '{}'::jsonb,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES customers(id),
    payment_id UUID NOT NULL REFERENCES payments(id),
    channel VARCHAR(20) NOT NULL,
    recipient VARCHAR(255) NOT NULL,
    template VARCHAR(150) NOT NULL,
    status VARCHAR(20) NOT NULL,
    retry_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    actor_id UUID,
    actor_role VARCHAR(20) NOT NULL,
    action VARCHAR(100) NOT NULL,
    target_entity VARCHAR(100) NOT NULL,
    target_id UUID,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE settlement_files (
    id UUID PRIMARY KEY,
    biller_id UUID NOT NULL REFERENCES billers(id),
    settlement_date DATE NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE settlement_records (
    id UUID PRIMARY KEY,
    settlement_file_id UUID NOT NULL REFERENCES settlement_files(id),
    biller_reference VARCHAR(150) NOT NULL,
    payment_reference VARCHAR(150) NOT NULL,
    amount NUMERIC(19,2) NOT NULL,
    settlement_status VARCHAR(20) NOT NULL
);

CREATE TABLE reconciliation_reports (
    id UUID PRIMARY KEY,
    settlement_file_id UUID NOT NULL REFERENCES settlement_files(id),
    generated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    matched_count INTEGER NOT NULL,
    unmatched_count INTEGER NOT NULL,
    discrepancy_count INTEGER NOT NULL
);

CREATE TABLE reconciliation_discrepancies (
    id UUID PRIMARY KEY,
    report_id UUID NOT NULL REFERENCES reconciliation_reports(id),
    payment_id UUID REFERENCES payments(id),
    payment_reference VARCHAR(150) NOT NULL,
    settlement_reference VARCHAR(150) NOT NULL,
    paylink_state VARCHAR(30) NOT NULL,
    settlement_state VARCHAR(20) NOT NULL,
    description VARCHAR(500) NOT NULL
);

ALTER TABLE payments
    ADD CONSTRAINT payments_current_state_check
    CHECK (current_state IN (
        'Initiated', 'FundsHeld', 'SentToBiller', 'Completed',
        'Failed', 'Unknown', 'Rejected', 'Refunded'
    ));

ALTER TABLE ledger_entries
    ADD CONSTRAINT ledger_entries_type_check
    CHECK (type IN (
        'TOP_UP', 'HOLD', 'RELEASE_HOLD', 'DEBIT',
        'FEE_INCOME', 'COMMISSION', 'REFUND'
    ));

ALTER TABLE ledger_entries
    ADD CONSTRAINT ledger_entries_amount_not_zero
    CHECK (amount <> 0);

CREATE INDEX idx_payments_customer_id ON payments(customer_id);
CREATE INDEX idx_payments_wallet_id ON payments(wallet_id);
CREATE INDEX idx_payments_current_state ON payments(current_state);
CREATE INDEX idx_payment_transitions_payment_id ON payment_transitions(payment_id);
CREATE INDEX idx_ledger_entries_wallet_id ON ledger_entries(wallet_id);
CREATE INDEX idx_ledger_entries_payment_id ON ledger_entries(payment_id);
CREATE INDEX idx_notifications_payment_id ON notifications(payment_id);
CREATE INDEX idx_settlement_records_payment_reference
    ON settlement_records(payment_reference);
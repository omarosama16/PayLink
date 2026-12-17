INSERT INTO fee_and_limit_config (
    id, basic_daily_limit, verified_daily_limit, min_single_payment_amount,
    max_single_payment_amount, commission_rate, velocity_payment_threshold,
    velocity_window_seconds, velocity_block_minutes, updated_at
) VALUES (
    '00000000-0000-0000-0000-000000000301', 5000.00, 30000.00, 5.00,
    10000.00, 0.4000, 5, 60, 10, CURRENT_TIMESTAMP
);

INSERT INTO fee_rules (id, config_id, strategy_type, service_category, parameters, enabled) VALUES
    ('00000000-0000-0000-0000-000000000311', '00000000-0000-0000-0000-000000000301', 'FIXED', 'ELECTRICITY', '{"amount": 2.50}'::jsonb, TRUE),
    ('00000000-0000-0000-0000-000000000312', '00000000-0000-0000-0000-000000000301', 'FIXED', 'WATER', '{"amount": 2.50}'::jsonb, TRUE),
    ('00000000-0000-0000-0000-000000000313', '00000000-0000-0000-0000-000000000301', 'PERCENTAGE', 'MOBILE', '{"rate": 0.015, "minimum": 1.00}'::jsonb, TRUE),
    ('00000000-0000-0000-0000-000000000314', '00000000-0000-0000-0000-000000000301', 'TIERED', 'INTERNET', '{"threshold": 200.00, "lowFee": 2.00, "highFee": 4.00}'::jsonb, TRUE);

INSERT INTO billers (id, code, name, protocol, active) VALUES
    ('00000000-0000-0000-0000-000000000101', 'ELECTROCO', 'ElectroCo Electricity', 'REST_JSON', TRUE),
    ('00000000-0000-0000-0000-000000000102', 'AQUACO', 'AquaCo Water', 'SOAP_XML', TRUE),
    ('00000000-0000-0000-0000-000000000103', 'TOPUPNET', 'TopUpNet Mobile', 'ASYNC_REST', TRUE),
    ('00000000-0000-0000-0000-000000000104', 'NETCO', 'NetCo Internet', 'DAILY_BATCH_CSV', TRUE);

INSERT INTO services (id, biller_id, name, category, required_fields, min_amount, max_amount, active) VALUES
    ('00000000-0000-0000-0000-000000000201', '00000000-0000-0000-0000-000000000101', 'Electricity bill', 'ELECTRICITY', '["meterNumber"]'::jsonb, 5.00, 10000.00, TRUE),
    ('00000000-0000-0000-0000-000000000202', '00000000-0000-0000-0000-000000000102', 'Water bill', 'WATER', '["accountNumber"]'::jsonb, 5.00, 10000.00, TRUE),
    ('00000000-0000-0000-0000-000000000203', '00000000-0000-0000-0000-000000000103', 'Mobile top-up', 'MOBILE', '["phoneNumber"]'::jsonb, 5.00, 10000.00, TRUE),
    ('00000000-0000-0000-0000-000000000204', '00000000-0000-0000-0000-000000000104', 'Internet bill', 'INTERNET', '["accountNumber"]'::jsonb, 5.00, 10000.00, TRUE);

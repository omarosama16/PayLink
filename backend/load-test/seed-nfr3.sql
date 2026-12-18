CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Run only against a disposable database that has already applied Flyway migrations.
INSERT INTO customers (id, name, phone, verification_level, blocked, password_hash)
SELECT
    ('10000000-0000-4000-8000-' || lpad(to_hex(n), 12, '0'))::uuid,
    'NFR3 Load Customer ' || n,
    '+201990' || lpad(n::text, 7, '0'),
    'VERIFIED', FALSE,
    crypt('password123', gen_salt('bf', 10))
FROM generate_series(1, 2000) AS n
ON CONFLICT (id) DO NOTHING;

INSERT INTO wallets (id, customer_id, currency)
SELECT
    ('20000000-0000-4000-8000-' || lpad(to_hex(n), 12, '0'))::uuid,
    ('10000000-0000-4000-8000-' || lpad(to_hex(n), 12, '0'))::uuid,
    'EGP'
FROM generate_series(1, 2000) AS n
ON CONFLICT (customer_id) DO NOTHING;

WITH seeds AS (
    SELECT
        gen_random_uuid() AS ledger_id,
        ('20000000-0000-4000-8000-' || lpad(to_hex(n), 12, '0'))::uuid AS wallet_id,
        gen_random_uuid() AS audit_id,
        n
    FROM generate_series(1, 2000) AS n
), inserted AS (
    INSERT INTO ledger_entries (id, wallet_id, payment_id, type, amount, reference, created_at)
    SELECT ledger_id, wallet_id, NULL, 'TOP_UP', 30007.50,
        'NFR3-LOAD-SEED-' || n || '-' || ledger_id, CURRENT_TIMESTAMP
    FROM seeds
    RETURNING id, wallet_id, reference
)
INSERT INTO audit_logs (id, actor_id, actor_role, action, target_entity, target_id, reason, created_at)
SELECT gen_random_uuid(), NULL, 'SYSTEM', 'TOP_UP', 'LedgerEntry', id,
    'Disposable NFR-3 load-test wallet funding', CURRENT_TIMESTAMP
FROM inserted;

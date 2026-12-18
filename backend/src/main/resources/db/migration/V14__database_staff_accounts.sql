CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE IF NOT EXISTS staff_accounts (
    username VARCHAR(80) PRIMARY KEY,
    display_name VARCHAR(150) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'SUPPORT')),
    password_hash VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO staff_accounts (username, display_name, role, password_hash)
VALUES
    ('admin', 'PayLink Administrator', 'ADMIN', crypt('PayLinkAdmin2026!', gen_salt('bf', 10))),
    ('support', 'PayLink Support', 'SUPPORT', crypt('PayLinkSupport2026!', gen_salt('bf', 10)))
ON CONFLICT (username) DO UPDATE
SET display_name = EXCLUDED.display_name,
    role = EXCLUDED.role,
    password_hash = EXCLUDED.password_hash,
    active = TRUE;

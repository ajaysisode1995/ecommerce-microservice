-- V1__create_users_table.sql
CREATE TABLE IF NOT EXISTS users (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name            VARCHAR(100)  NOT NULL,
    last_name             VARCHAR(100)  NOT NULL,
    email                 VARCHAR(255)  NOT NULL UNIQUE,
    password_hash         TEXT          NOT NULL,
    phone_number          VARCHAR(20),
    role                  VARCHAR(20)   NOT NULL DEFAULT 'CUSTOMER',
    status                VARCHAR(20)   NOT NULL DEFAULT 'PENDING_VERIFICATION',
    email_verified        BOOLEAN       NOT NULL DEFAULT FALSE,
    failed_login_attempts INTEGER       NOT NULL DEFAULT 0,
    locked_until          TIMESTAMPTZ,
    last_login_at         TIMESTAMPTZ,
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    version               BIGINT        NOT NULL DEFAULT 0,

    CONSTRAINT chk_users_role   CHECK (role   IN ('CUSTOMER', 'ADMIN', 'SELLER')),
    CONSTRAINT chk_users_status CHECK (status IN ('PENDING_VERIFICATION', 'ACTIVE', 'SUSPENDED', 'DELETED'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_users_email  ON users(email);
CREATE UNIQUE INDEX IF NOT EXISTS uk_users_phone  ON users(phone_number) WHERE phone_number IS NOT NULL;
CREATE        INDEX IF NOT EXISTS idx_users_status ON users(status);
CREATE        INDEX IF NOT EXISTS idx_users_created ON users(created_at DESC);

-- Auto-update updated_at trigger
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

COMMENT ON TABLE users IS 'Core users table for the e-commerce platform';
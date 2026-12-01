-- Initial schema for the Wallet & Expense Ledger API.
-- Money columns use NUMERIC(19, 4) to match Java BigDecimal without floating-point rounding drift.

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE wallets (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    balance NUMERIC(19, 4) NOT NULL DEFAULT 0.0000,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_wallets_user_currency UNIQUE (user_id, currency),
    CONSTRAINT chk_wallets_balance_non_negative CHECK (balance >= 0)
);

CREATE TABLE ledger_entries (
    id BIGSERIAL PRIMARY KEY,
    wallet_id BIGINT NOT NULL REFERENCES wallets(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL,
    amount NUMERIC(19, 4) NOT NULL,
    balance_after NUMERIC(19, 4) NOT NULL,
    category VARCHAR(30) NOT NULL,
    description VARCHAR(255),
    reference_id UUID,
    idempotency_key VARCHAR(128),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_ledger_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_ledger_balance_after_non_negative CHECK (balance_after >= 0),
    -- Scope idempotency keys per wallet so two users cannot collide on the same client key.
    -- PostgreSQL allows multiple NULLs in a UNIQUE constraint, so optional keys work cleanly.
    CONSTRAINT uq_ledger_wallet_idempotency UNIQUE (wallet_id, idempotency_key)
);

-- Supports paginated history queries and date-bounded monthly summaries.
CREATE INDEX idx_ledger_entries_wallet_created
    ON ledger_entries (wallet_id, created_at DESC);

CREATE INDEX idx_ledger_entries_wallet_type_category
    ON ledger_entries (wallet_id, type, category);

CREATE INDEX idx_ledger_entries_reference_id
    ON ledger_entries (reference_id)
    WHERE reference_id IS NOT NULL;

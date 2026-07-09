-- V7: Branch Cash Balance and Ledger Enhancements
ALTER TABLE branch_ledgers ADD COLUMN is_closed BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE branch_cash_balances (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    branch_id           UUID NOT NULL REFERENCES branches(id),
    business_date       DATE NOT NULL,
    opening_balance     DECIMAL(14,2) NOT NULL DEFAULT 0,
    cash_received       DECIMAL(14,2) NOT NULL DEFAULT 0,
    cash_paid           DECIMAL(14,2) NOT NULL DEFAULT 0,
    closing_balance     DECIMAL(14,2) NOT NULL DEFAULT 0,
    expected_balance    DECIMAL(14,2) NOT NULL DEFAULT 0,
    actual_balance      DECIMAL(14,2) NOT NULL DEFAULT 0,
    difference          DECIMAL(14,2) NOT NULL DEFAULT 0,
    status              VARCHAR(30) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ,
    UNIQUE(branch_id, business_date)
);

CREATE INDEX idx_branch_cash_date ON branch_cash_balances(business_date DESC);

-- Ensure idempotency for ledger entries (a settlement can only create a specific entry type once per ledger)
ALTER TABLE ledger_entries ADD CONSTRAINT uk_ledger_entry_ref UNIQUE (branch_ledger_id, reference_type, reference_id, entry_type);

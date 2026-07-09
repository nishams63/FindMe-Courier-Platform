-- V5: Create parcels, parcel_tracking, cod_records, topay_records, and settlements tables

-- Parcels table
CREATE TABLE parcels (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id              UUID NOT NULL REFERENCES companies(id),
    tracking_number         VARCHAR(30) NOT NULL,
    seller_id               UUID REFERENCES sellers(id),
    sender_name             VARCHAR(200) NOT NULL,
    sender_phone            VARCHAR(20) NOT NULL,
    sender_address          VARCHAR(500),
    receiver_name           VARCHAR(200) NOT NULL,
    receiver_phone          VARCHAR(20) NOT NULL,
    receiver_address        VARCHAR(500) NOT NULL,
    receiver_city           VARCHAR(100),
    receiver_state          VARCHAR(100),
    receiver_pincode        VARCHAR(10),
    origin_branch_id        UUID NOT NULL REFERENCES branches(id),
    destination_branch_id   UUID NOT NULL REFERENCES branches(id),
    current_branch_id       UUID REFERENCES branches(id),
    delivery_agent_id       UUID REFERENCES users(id),
    parcel_type             VARCHAR(30) DEFAULT 'DOCUMENT',
    weight                  DECIMAL(10,2),
    dimensions              VARCHAR(50),
    payment_type            VARCHAR(20) NOT NULL DEFAULT 'PREPAID',
    cod_amount              DECIMAL(12,2) DEFAULT 0,
    courier_charge          DECIMAL(12,2) DEFAULT 0,
    total_amount            DECIMAL(12,2) DEFAULT 0,
    status                  VARCHAR(30) NOT NULL DEFAULT 'BOOKED',
    qr_code                 TEXT,
    barcode                 VARCHAR(100),
    delivery_proof_url      VARCHAR(500),
    signature_url           VARCHAR(500),
    delivery_photo_url      VARCHAR(500),
    delivery_latitude       DECIMAL(10,7),
    delivery_longitude      DECIMAL(10,7),
    remarks                 VARCHAR(500),
    is_deleted              BOOLEAN NOT NULL DEFAULT FALSE,
    version                 BIGINT DEFAULT 0,
    booked_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    picked_up_at            TIMESTAMPTZ,
    delivered_at            TIMESTAMPTZ,
    expected_delivery_at    TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ,
    created_by              UUID,
    updated_by              UUID
);

CREATE UNIQUE INDEX uk_tracking_number ON parcels(tracking_number) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_company ON parcels(company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_seller ON parcels(seller_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_status ON parcels(status) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_origin ON parcels(origin_branch_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_dest ON parcels(destination_branch_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_current ON parcels(current_branch_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_agent ON parcels(delivery_agent_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_payment ON parcels(payment_type) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_booked ON parcels(booked_at DESC) WHERE is_deleted = FALSE;
CREATE INDEX idx_parcel_receiver_phone ON parcels(receiver_phone) WHERE is_deleted = FALSE;

-- Parcel tracking history
CREATE TABLE parcel_tracking (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parcel_id       UUID NOT NULL REFERENCES parcels(id),
    status          VARCHAR(30) NOT NULL,
    location        VARCHAR(200),
    remarks         VARCHAR(500),
    updated_by      UUID REFERENCES users(id),
    latitude        DECIMAL(10,7),
    longitude       DECIMAL(10,7),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_tracking_parcel ON parcel_tracking(parcel_id);
CREATE INDEX idx_tracking_status ON parcel_tracking(status);
CREATE INDEX idx_tracking_created ON parcel_tracking(created_at DESC);

-- COD records
CREATE TABLE cod_records (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID NOT NULL REFERENCES companies(id),
    parcel_id       UUID NOT NULL REFERENCES parcels(id),
    amount          DECIMAL(12,2) NOT NULL,
    collected_by    UUID REFERENCES users(id),
    branch_id       UUID REFERENCES branches(id),
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    collected_at    TIMESTAMPTZ,
    deposited_at    TIMESTAMPTZ,
    remarks         VARCHAR(500),
    is_deleted      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ
);

CREATE INDEX idx_cod_company ON cod_records(company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_cod_parcel ON cod_records(parcel_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_cod_status ON cod_records(status) WHERE is_deleted = FALSE;
CREATE INDEX idx_cod_collector ON cod_records(collected_by) WHERE is_deleted = FALSE;
CREATE INDEX idx_cod_branch ON cod_records(branch_id) WHERE is_deleted = FALSE;

-- TOPAY records
CREATE TABLE topay_records (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID NOT NULL REFERENCES companies(id),
    parcel_id       UUID NOT NULL REFERENCES parcels(id),
    amount          DECIMAL(12,2) NOT NULL,
    collected_by    UUID REFERENCES users(id),
    branch_id       UUID REFERENCES branches(id),
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    collected_at    TIMESTAMPTZ,
    deposited_at    TIMESTAMPTZ,
    remarks         VARCHAR(500),
    is_deleted      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ
);

CREATE INDEX idx_topay_company ON topay_records(company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_topay_parcel ON topay_records(parcel_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_topay_status ON topay_records(status) WHERE is_deleted = FALSE;

-- Settlements
CREATE TABLE settlements (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID NOT NULL REFERENCES companies(id),
    reference_id        VARCHAR(50) NOT NULL,
    amount              DECIMAL(12,2) NOT NULL,
    from_entity_type    VARCHAR(20) NOT NULL,
    from_entity_id      UUID NOT NULL,
    to_entity_type      VARCHAR(20) NOT NULL,
    to_entity_id        UUID NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    proof_url           VARCHAR(500),
    remarks             VARCHAR(500),
    approved_by         UUID REFERENCES users(id),
    is_deleted          BOOLEAN NOT NULL DEFAULT FALSE,
    version             BIGINT DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ,
    settled_at          TIMESTAMPTZ
);

CREATE UNIQUE INDEX uk_settlement_ref ON settlements(reference_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_settlement_company ON settlements(company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_settlement_status ON settlements(status) WHERE is_deleted = FALSE;
CREATE INDEX idx_settlement_from ON settlements(from_entity_type, from_entity_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_settlement_to ON settlements(to_entity_type, to_entity_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_settlement_created ON settlements(created_at DESC) WHERE is_deleted = FALSE;

-- Branch Ledger
CREATE TABLE branch_ledgers (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    branch_id           UUID NOT NULL REFERENCES branches(id),
    company_id          UUID NOT NULL REFERENCES companies(id),
    ledger_date         DATE NOT NULL,
    opening_balance     DECIMAL(14,2) NOT NULL DEFAULT 0,
    cod_collected       DECIMAL(14,2) NOT NULL DEFAULT 0,
    topay_collected     DECIMAL(14,2) NOT NULL DEFAULT 0,
    amount_received     DECIMAL(14,2) NOT NULL DEFAULT 0,
    amount_sent         DECIMAL(14,2) NOT NULL DEFAULT 0,
    closing_balance     DECIMAL(14,2) NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ,
    UNIQUE(branch_id, ledger_date)
);

CREATE INDEX idx_ledger_branch ON branch_ledgers(branch_id);
CREATE INDEX idx_ledger_date ON branch_ledgers(ledger_date DESC);
CREATE INDEX idx_ledger_company ON branch_ledgers(company_id);

-- Ledger Entries
CREATE TABLE ledger_entries (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    branch_ledger_id    UUID NOT NULL REFERENCES branch_ledgers(id),
    entry_type          VARCHAR(30) NOT NULL,
    amount              DECIMAL(12,2) NOT NULL,
    reference           VARCHAR(100),
    reference_type      VARCHAR(30),
    reference_id        UUID,
    remarks             VARCHAR(500),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_lentry_ledger ON ledger_entries(branch_ledger_id);

-- Accounting Entries (Double-entry)
CREATE TABLE accounting_entries (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID NOT NULL REFERENCES companies(id),
    voucher_number      VARCHAR(50) NOT NULL,
    reference_number    VARCHAR(50),
    entry_type          VARCHAR(20) NOT NULL,
    debit               DECIMAL(14,2) NOT NULL DEFAULT 0,
    credit              DECIMAL(14,2) NOT NULL DEFAULT 0,
    balance             DECIMAL(14,2) NOT NULL DEFAULT 0,
    account_name        VARCHAR(100) NOT NULL,
    description         VARCHAR(500),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_acct_company ON accounting_entries(company_id);
CREATE INDEX idx_acct_voucher ON accounting_entries(voucher_number);
CREATE INDEX idx_acct_account ON accounting_entries(account_name);
CREATE INDEX idx_acct_created ON accounting_entries(created_at DESC);

-- Tracking number sequence per company
CREATE SEQUENCE IF NOT EXISTS tracking_number_seq START WITH 100001;

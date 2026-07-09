-- V4: Create branches, hubs, and sellers tables
-- Also seeds a default Super Admin company and user

-- Hubs table
CREATE TABLE hubs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID NOT NULL REFERENCES companies(id),
    name            VARCHAR(200) NOT NULL,
    code            VARCHAR(20) NOT NULL,
    address         VARCHAR(500),
    city            VARCHAR(100),
    state           VARCHAR(100),
    contact         VARCHAR(20),
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    is_deleted      BOOLEAN NOT NULL DEFAULT FALSE,
    version         BIGINT DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ,
    created_by      UUID,
    updated_by      UUID
);

CREATE UNIQUE INDEX uk_hub_code_company ON hubs(code, company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_hub_company ON hubs(company_id) WHERE is_deleted = FALSE;

-- Branches table
CREATE TABLE branches (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID NOT NULL REFERENCES companies(id),
    hub_id          UUID REFERENCES hubs(id),
    name            VARCHAR(200) NOT NULL,
    code            VARCHAR(20) NOT NULL,
    address         VARCHAR(500),
    city            VARCHAR(100),
    state           VARCHAR(100),
    contact         VARCHAR(20),
    manager_id      UUID,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    is_deleted      BOOLEAN NOT NULL DEFAULT FALSE,
    version         BIGINT DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ,
    created_by      UUID,
    updated_by      UUID
);

CREATE UNIQUE INDEX uk_branch_code_company ON branches(code, company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_branch_company ON branches(company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_branch_hub ON branches(hub_id) WHERE is_deleted = FALSE;

-- Sellers table
CREATE TABLE sellers (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID NOT NULL REFERENCES companies(id),
    name            VARCHAR(200) NOT NULL,
    mobile          VARCHAR(20),
    email           VARCHAR(150),
    gst_number      VARCHAR(20),
    bank_account    VARCHAR(30),
    ifsc_code       VARCHAR(15),
    upi_id          VARCHAR(100),
    address         VARCHAR(500),
    city            VARCHAR(100),
    state           VARCHAR(100),
    pincode         VARCHAR(10),
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    is_deleted      BOOLEAN NOT NULL DEFAULT FALSE,
    version         BIGINT DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ,
    created_by      UUID,
    updated_by      UUID
);

CREATE INDEX idx_seller_company ON sellers(company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_seller_mobile ON sellers(mobile) WHERE is_deleted = FALSE;
CREATE INDEX idx_seller_email ON sellers(email) WHERE is_deleted = FALSE;

-- Add FK from users.branch_id to branches
ALTER TABLE users ADD CONSTRAINT fk_user_branch FOREIGN KEY (branch_id) REFERENCES branches(id);
ALTER TABLE users ADD CONSTRAINT fk_user_hub FOREIGN KEY (hub_id) REFERENCES hubs(id);

-- Seed default platform company and super admin
-- Password: Admin@123 (BCrypt hash)
INSERT INTO companies (id, name, code, domain, plan_type, is_active)
VALUES (
    'a0000000-0000-0000-0000-000000000001',
    'Find Me Platform',
    'FINDME',
    'platform.findme.com',
    'ENTERPRISE',
    TRUE
);

INSERT INTO users (id, full_name, email, mobile, password_hash, role, company_id, is_active, is_email_verified)
VALUES (
    'b0000000-0000-0000-0000-000000000001',
    'Super Admin',
    'admin@findme.com',
    '+919999999999',
    '$2a$12$6NLIeP7YPIzjWPxDOva5CO1hdK/egRBCBPFg9yFnS0BQLeWwW6RPi',
    'SUPER_ADMIN',
    'a0000000-0000-0000-0000-000000000001',
    TRUE,
    TRUE
);

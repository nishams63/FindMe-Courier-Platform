-- V2: Create users table
CREATE TABLE users (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name           VARCHAR(200) NOT NULL,
    email               VARCHAR(150) NOT NULL,
    mobile              VARCHAR(20),
    password_hash       VARCHAR(255) NOT NULL,
    role                VARCHAR(30) NOT NULL,
    company_id          UUID NOT NULL REFERENCES companies(id),
    branch_id           UUID,
    hub_id              UUID,
    avatar_url          VARCHAR(500),
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    is_email_verified   BOOLEAN NOT NULL DEFAULT FALSE,
    is_deleted          BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at       TIMESTAMPTZ,
    last_login_ip       VARCHAR(50),
    version             BIGINT DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ,
    created_by          UUID,
    updated_by          UUID
);

CREATE UNIQUE INDEX uk_user_email_company ON users(email, company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_user_company ON users(company_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_user_role ON users(role) WHERE is_deleted = FALSE;
CREATE INDEX idx_user_branch ON users(branch_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_user_mobile ON users(mobile) WHERE is_deleted = FALSE;

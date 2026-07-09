-- V1: Create companies table (tenant root entity)
CREATE TABLE companies (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(200) NOT NULL,
    code            VARCHAR(20) NOT NULL,
    domain          VARCHAR(100),
    address         VARCHAR(500),
    city            VARCHAR(100),
    state           VARCHAR(100),
    phone           VARCHAR(20),
    email           VARCHAR(150),
    gst_number      VARCHAR(20),
    logo_url        VARCHAR(500),
    plan_type       VARCHAR(20) NOT NULL DEFAULT 'STARTER',
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    is_deleted      BOOLEAN NOT NULL DEFAULT FALSE,
    version         BIGINT DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ,
    created_by      UUID,
    updated_by      UUID
);

CREATE UNIQUE INDEX idx_company_code ON companies(code) WHERE is_deleted = FALSE;
CREATE UNIQUE INDEX idx_company_domain ON companies(domain) WHERE is_deleted = FALSE AND domain IS NOT NULL;

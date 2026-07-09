-- V15: Create permission tables
-- ROLLBACK PROCEDURE:
-- DROP TABLE IF EXISTS employee_permissions;
-- DROP TABLE IF EXISTS employee_roles;
-- DROP TABLE IF EXISTS role_permissions;
-- DROP TABLE IF EXISTS roles;
-- DROP TABLE IF EXISTS permissions;
-- DELETE FROM schema_version WHERE version = '15';

-- 1. Permissions table
CREATE TABLE permissions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code            VARCHAR(50) NOT NULL,
    description     VARCHAR(255),
    is_deleted      BOOLEAN NOT NULL DEFAULT FALSE,
    version         BIGINT DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ,
    created_by      UUID,
    updated_by      UUID
);

CREATE UNIQUE INDEX uk_permission_code ON permissions(code) WHERE is_deleted = FALSE;

-- 2. Roles table (company_id is nullable for platform-wide/global roles)
CREATE TABLE roles (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID REFERENCES companies(id),
    name            VARCHAR(100) NOT NULL,
    code            VARCHAR(50) NOT NULL,
    description     VARCHAR(255),
    is_deleted      BOOLEAN NOT NULL DEFAULT FALSE,
    version         BIGINT DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ,
    created_by      UUID,
    updated_by      UUID
);

CREATE UNIQUE INDEX uk_role_code_company ON roles(code, COALESCE(company_id, '00000000-0000-0000-0000-000000000000')) WHERE is_deleted = FALSE;

-- 3. Role Permissions mapping (Many-to-Many)
CREATE TABLE role_permissions (
    role_id         UUID NOT NULL REFERENCES roles(id),
    permission_id   UUID NOT NULL REFERENCES permissions(id),
    PRIMARY KEY (role_id, permission_id)
);

-- 4. Employee Roles mapping (Many-to-Many)
CREATE TABLE employee_roles (
    employee_id     UUID NOT NULL REFERENCES users(id),
    role_id         UUID NOT NULL REFERENCES roles(id),
    PRIMARY KEY (employee_id, role_id)
);

-- 5. Employee Permissions direct overrides
CREATE TABLE employee_permissions (
    employee_id     UUID NOT NULL REFERENCES users(id),
    permission_id   UUID NOT NULL REFERENCES permissions(id),
    is_granted      BOOLEAN NOT NULL,
    PRIMARY KEY (employee_id, permission_id)
);

-- Seed default permissions
INSERT INTO permissions (id, code, description) VALUES
('d0000000-0000-0000-0000-000000000001', 'BOOK_PARCEL', 'Create parcel bookings'),
('d0000000-0000-0000-0000-000000000002', 'PICK_UP_PARCEL', 'Mark parcel picked up from seller'),
('d0000000-0000-0000-0000-000000000003', 'RECEIVE_PARCEL', 'Acknowledge manifest arrival at branch/hub'),
('d0000000-0000-0000-0000-000000000004', 'DISPATCH_PARCEL', 'Create outgoing manifest & transit dispatch'),
('d0000000-0000-0000-0000-000000000005', 'ASSIGN_PARCEL', 'Assign parcel to delivery agent'),
('d0000000-0000-0000-0000-000000000006', 'DELIVER_PARCEL', 'Input signature/photo and mark delivered'),
('d0000000-0000-0000-0000-000000000007', 'VERIFY_OTP', 'Submit client OTP for verification'),
('d0000000-0000-0000-0000-000000000008', 'COLLECT_COD', 'Collect COD amount from receiver'),
('d0000000-0000-0000-0000-000000000009', 'RECONCILE_COD', 'Verify branch agent cash collections'),
('d0000000-0000-0000-0000-000000000010', 'INITIATE_SETTLEMENT', 'Submit branch/cashier cash settlements'),
('d0000000-0000-0000-0000-000000000011', 'APPROVE_SETTLEMENT', 'Finalize and close settlement cycles'),
('d0000000-0000-0000-0000-000000000012', 'VIEW_REPORTS', 'View financial, performance & volume data'),
('d0000000-0000-0000-0000-000000000013', 'MANAGE_USERS', 'Create/update employees and roles'),
('d0000000-0000-0000-0000-000000000014', 'MANAGE_BRANCHES', 'Manage regional hubs, branches and cities'),
('d0000000-0000-0000-0000-000000000015', 'AUDIT_LOGS_VIEW', 'Access activity log files'),
('d0000000-0000-0000-0000-000000000016', 'SUPPORT_TICKETS', 'Edit client details or bypass lockouts');

-- Seed default global roles (company_id IS NULL)
INSERT INTO roles (id, name, code, description) VALUES
('e0000000-0000-0000-0000-000000000001', 'Super Admin', 'SUPER_ADMIN', 'Platform Super Administrator'),
('e0000000-0000-0000-0000-000000000002', 'Company Admin', 'COMPANY_ADMIN', 'Company Administrator'),
('e0000000-0000-0000-0000-000000000003', 'Hub Manager', 'HUB_MANAGER', 'Manager of regional sorting hub'),
('e0000000-0000-0000-0000-000000000004', 'Branch Manager', 'BRANCH_MANAGER', 'Manager of local branch'),
('e0000000-0000-0000-0000-000000000005', 'Accountant', 'ACCOUNTANT', 'Financial officer'),
('e0000000-0000-0000-0000-000000000006', 'Delivery Agent', 'DELIVERY_AGENT', 'Last-mile delivery rider'),
('e0000000-0000-0000-0000-000000000007', 'Seller', 'SELLER', 'Merchant shipper');

-- Seed default Role-Permission mappings
-- SUPER_ADMIN permissions (All 16)
INSERT INTO role_permissions (role_id, permission_id)
SELECT 'e0000000-0000-0000-0000-000000000001', id FROM permissions;

-- COMPANY_ADMIN permissions (All 16)
INSERT INTO role_permissions (role_id, permission_id)
SELECT 'e0000000-0000-0000-0000-000000000002', id FROM permissions;

-- HUB_MANAGER permissions
INSERT INTO role_permissions (role_id, permission_id) VALUES
('e0000000-0000-0000-0000-000000000003', 'd0000000-0000-0000-0000-000000000003'), -- RECEIVE_PARCEL
('e0000000-0000-0000-0000-000000000003', 'd0000000-0000-0000-0000-000000000004'), -- DISPATCH_PARCEL
('e0000000-0000-0000-0000-000000000003', 'd0000000-0000-0000-0000-000000000005'), -- ASSIGN_PARCEL
('e0000000-0000-0000-0000-000000000003', 'd0000000-0000-0000-0000-000000000007'), -- VERIFY_OTP
('e0000000-0000-0000-0000-000000000003', 'd0000000-0000-0000-0000-000000000012'), -- VIEW_REPORTS
('e0000000-0000-0000-0000-000000000003', 'd0000000-0000-0000-0000-000000000013'); -- MANAGE_USERS

-- BRANCH_MANAGER permissions
INSERT INTO role_permissions (role_id, permission_id) VALUES
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000001'), -- BOOK_PARCEL
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000002'), -- PICK_UP_PARCEL
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000003'), -- RECEIVE_PARCEL
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000004'), -- DISPATCH_PARCEL
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000005'), -- ASSIGN_PARCEL
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000007'), -- VERIFY_OTP
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000009'), -- RECONCILE_COD
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000010'), -- INITIATE_SETTLEMENT
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000012'), -- VIEW_REPORTS
('e0000000-0000-0000-0000-000000000004', 'd0000000-0000-0000-0000-000000000013'); -- MANAGE_USERS

-- ACCOUNTANT permissions
INSERT INTO role_permissions (role_id, permission_id) VALUES
('e0000000-0000-0000-0000-000000000005', 'd0000000-0000-0000-0000-000000000009'), -- RECONCILE_COD
('e0000000-0000-0000-0000-000000000005', 'd0000000-0000-0000-0000-000000000010'), -- INITIATE_SETTLEMENT
('e0000000-0000-0000-0000-000000000005', 'd0000000-0000-0000-0000-000000000011'), -- APPROVE_SETTLEMENT
('e0000000-0000-0000-0000-000000000005', 'd0000000-0000-0000-0000-000000000012'); -- VIEW_REPORTS

-- DELIVERY_AGENT permissions
INSERT INTO role_permissions (role_id, permission_id) VALUES
('e0000000-0000-0000-0000-000000000006', 'd0000000-0000-0000-0000-000000000002'), -- PICK_UP_PARCEL
('e0000000-0000-0000-0000-000000000006', 'd0000000-0000-0000-0000-000000000006'), -- DELIVER_PARCEL
('e0000000-0000-0000-0000-000000000006', 'd0000000-0000-0000-0000-000000000007'), -- VERIFY_OTP
('e0000000-0000-0000-0000-000000000006', 'd0000000-0000-0000-0000-000000000008'); -- COLLECT_COD

-- SELLER permissions
INSERT INTO role_permissions (role_id, permission_id) VALUES
('e0000000-0000-0000-0000-000000000007', 'd0000000-0000-0000-0000-000000000001'); -- BOOK_PARCEL

-- ====================================================================
-- PHASE 1 MIGRATION: Multi-tenancy, Branding, RBAC, Staff & Audit
-- ====================================================================

-- 1. Tenant Branding
CREATE TABLE IF NOT EXISTS tenant_branding (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE UNIQUE,
    display_name VARCHAR(255) NOT NULL,
    logo_url VARCHAR(1024),
    icon_url VARCHAR(1024),
    splash_url VARCHAR(1024),
    primary_color VARCHAR(32) NOT NULL DEFAULT '#D4AF37',
    secondary_color VARCHAR(32) NOT NULL DEFAULT '#B8860B',
    accent_color VARCHAR(32) NOT NULL DEFAULT '#F5ECC8',
    font_family VARCHAR(64) NOT NULL DEFAULT 'Outfit',
    support_phone VARCHAR(32) DEFAULT '+91 98765 43210',
    support_email VARCHAR(255) DEFAULT 'support@aurum.dev',
    whatsapp_number VARCHAR(32) DEFAULT '+919876543210',
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Kolkata',
    default_language VARCHAR(8) NOT NULL DEFAULT 'en',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Tenant Features (Feature Flags)
CREATE TABLE IF NOT EXISTS tenant_feature (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    feature_key VARCHAR(64) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT true,
    limit_value BIGINT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_tenant_feature UNIQUE (tenant_id, feature_key)
);

-- 3. Tenant Domains
CREATE TABLE IF NOT EXISTS tenant_domain (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    domain VARCHAR(255) NOT NULL UNIQUE,
    is_primary BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. Branches
CREATE TABLE IF NOT EXISTS branches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(32),
    email VARCHAR(255),
    address TEXT,
    city VARCHAR(100),
    state VARCHAR(100),
    pincode VARCHAR(16),
    is_head_office BOOLEAN NOT NULL DEFAULT false,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_branch_tenant_code UNIQUE (tenant_id, code)
);

-- 5. Roles & Permissions
CREATE TABLE IF NOT EXISTS roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255),
    is_system BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_role_tenant_name UNIQUE (tenant_id, name)
);

CREATE TABLE IF NOT EXISTS role_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission VARCHAR(64) NOT NULL,
    CONSTRAINT uk_role_permission UNIQUE (role_id, permission)
);

-- 6. Staff Master
CREATE TABLE IF NOT EXISTS staff_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    branch_id UUID REFERENCES branches(id) ON DELETE SET NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(32) NOT NULL,
    email VARCHAR(255),
    designation VARCHAR(128) DEFAULT 'Staff Member',
    password_hash VARCHAR(255) NOT NULL,
    photo_url VARCHAR(1024),
    joining_date DATE DEFAULT CURRENT_DATE,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_staff_tenant_code UNIQUE (tenant_id, code),
    CONSTRAINT uk_staff_tenant_phone UNIQUE (tenant_id, phone)
);

CREATE TABLE IF NOT EXISTS staff_roles (
    staff_id UUID NOT NULL REFERENCES staff_profiles(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (staff_id, role_id)
);

-- 7. Device Registrations (FCM Push / Platform)
CREATE TABLE IF NOT EXISTS device_registrations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    user_type VARCHAR(32) NOT NULL,
    device_id VARCHAR(255) NOT NULL,
    fcm_token VARCHAR(512),
    platform VARCHAR(32),
    last_seen_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_device_user UNIQUE (tenant_id, user_id, device_id)
);

-- 8. Append-Only Audit Log (AGENTS.md Rule 7)
CREATE TABLE IF NOT EXISTS audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    actor_id UUID,
    actor_type VARCHAR(32) NOT NULL,
    action VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id VARCHAR(128) NOT NULL,
    before_state JSONB,
    after_state JSONB,
    ip_address VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Block DELETE and UPDATE on audit_log
CREATE OR REPLACE FUNCTION prevent_audit_log_modification() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only. UPDATE and DELETE operations are strictly prohibited.';
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE TRIGGER trg_audit_log_immutable
BEFORE UPDATE OR DELETE ON audit_log
FOR EACH ROW EXECUTE FUNCTION prevent_audit_log_modification();

-- ====================================================================
-- ROW-LEVEL SECURITY (RLS) POLICIES
-- ====================================================================

ALTER TABLE tenant_branding ENABLE ROW LEVEL SECURITY;
ALTER TABLE tenant_feature ENABLE ROW LEVEL SECURITY;
ALTER TABLE tenant_domain ENABLE ROW LEVEL SECURITY;
ALTER TABLE branches ENABLE ROW LEVEL SECURITY;
ALTER TABLE roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE staff_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE device_registrations ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_log ENABLE ROW LEVEL SECURITY;

-- Note: RLS allows access when app.current_tenant_id matches OR if it is NULL (for background/super-admin tasks)
CREATE POLICY rls_tenant_branding ON tenant_branding FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

CREATE POLICY rls_tenant_feature ON tenant_feature FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

CREATE POLICY rls_tenant_domain ON tenant_domain FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

CREATE POLICY rls_branches ON branches FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

CREATE POLICY rls_roles ON roles FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

CREATE POLICY rls_role_permissions ON role_permissions FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

CREATE POLICY rls_staff_profiles ON staff_profiles FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

CREATE POLICY rls_device_registrations ON device_registrations FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

CREATE POLICY rls_audit_log ON audit_log FOR ALL
    USING (tenant_id = current_app_tenant_id() OR current_app_tenant_id() IS NULL);

-- ====================================================================
-- SEED DATA FOR DEMO TENANT
-- ====================================================================

-- 1. Demo Branding
INSERT INTO tenant_branding (
    tenant_id, display_name, primary_color, secondary_color, accent_color, font_family, support_phone, support_email
) VALUES (
    '00000000-0000-0000-0000-000000000001',
    'Demo Jewellers & Co',
    '#D4AF37',
    '#B8860B',
    '#F5ECC8',
    'Outfit',
    '+91 98765 43210',
    'owner@demojewellers.com'
) ON CONFLICT (tenant_id) DO NOTHING;

-- 2. Demo Features
INSERT INTO tenant_feature (tenant_id, feature_key, enabled, limit_value) VALUES
('00000000-0000-0000-0000-000000000001', 'GOLD_SCHEMES', true, NULL),
('00000000-0000-0000-0000-000000000001', 'DIGI_GOLD', true, NULL),
('00000000-0000-0000-0000-000000000001', 'DIGI_SILVER', true, NULL),
('00000000-0000-0000-0000-000000000001', 'RATE_ALERTS', true, NULL),
('00000000-0000-0000-0000-000000000001', 'ECOMMERCE', true, NULL),
('00000000-0000-0000-0000-000000000001', 'VIRTUAL_TRYON', true, NULL),
('00000000-0000-0000-0000-000000000001', 'AGENT_COLLECTION', true, NULL),
('00000000-0000-0000-0000-000000000001', 'BLUETOOTH_PRINT', true, NULL),
('00000000-0000-0000-0000-000000000001', 'WHATSAPP', true, NULL),
('00000000-0000-0000-0000-000000000001', 'SMS', true, NULL),
('00000000-0000-0000-0000-000000000001', 'EMAIL', true, NULL),
('00000000-0000-0000-0000-000000000001', 'PUSH', true, NULL),
('00000000-0000-0000-0000-000000000001', 'EMI', true, NULL),
('00000000-0000-0000-0000-000000000001', 'LOYALTY', true, NULL),
('00000000-0000-0000-0000-000000000001', 'GIFT_INVENTORY', true, NULL),
('00000000-0000-0000-0000-000000000001', 'INCENTIVES', true, NULL),
('00000000-0000-0000-0000-000000000001', 'TAG_PRINT', true, NULL),
('00000000-0000-0000-0000-000000000001', 'GST_INVOICING', true, NULL),
('00000000-0000-0000-0000-000000000001', 'AI_INSIGHTS', true, NULL),
('00000000-0000-0000-0000-000000000001', 'BULK_MESSAGING', true, NULL),
('00000000-0000-0000-0000-000000000001', 'PRODUCT_LIMIT', true, 200)
ON CONFLICT (tenant_id, feature_key) DO NOTHING;

-- 3. Demo Head Office Branch
INSERT INTO branches (
    id, tenant_id, code, name, phone, email, address, city, state, pincode, is_head_office
) VALUES (
    '00000000-0000-0000-0000-000000000010',
    '00000000-0000-0000-0000-000000000001',
    'HO-01',
    'T. Nagar Flagship Store',
    '+91 44 2434 5678',
    'flagship@demojewellers.com',
    '42, Usman Road, T. Nagar',
    'Chennai',
    'Tamil Nadu',
    '600017',
    true
) ON CONFLICT (tenant_id, code) DO NOTHING;

-- 4. Seed Standard Roles
INSERT INTO roles (id, tenant_id, name, description, is_system) VALUES
('00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000001', 'OWNER', 'Full platform access for jewelry business owner', true),
('00000000-0000-0000-0000-000000000102', '00000000-0000-0000-0000-000000000001', 'ADMIN', 'Store Administrator', true),
('00000000-0000-0000-0000-000000000103', '00000000-0000-0000-0000-000000000001', 'MANAGER', 'Branch and operations manager', true),
('00000000-0000-0000-0000-000000000104', '00000000-0000-0000-0000-000000000001', 'CASHIER', 'Counter billing and scheme collections', true),
('00000000-0000-0000-0000-000000000105', '00000000-0000-0000-0000-000000000001', 'SALES', 'Counter sales representative', true),
('00000000-0000-0000-0000-000000000106', '00000000-0000-0000-0000-000000000001', 'AGENT', 'Door-to-door chit collection agent', true),
('00000000-0000-0000-0000-000000000107', '00000000-0000-0000-0000-000000000001', 'ACCOUNTANT', 'Books, cash book, and day book keeper', true),
('00000000-0000-0000-0000-000000000108', '00000000-0000-0000-0000-000000000001', 'SUPPORT', 'Customer support and query desk', true)
ON CONFLICT (tenant_id, name) DO NOTHING;

-- 5. Seed OWNER Permissions (All core permissions)
INSERT INTO role_permissions (tenant_id, role_id, permission)
SELECT
    '00000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000101',
    p
FROM unnest(ARRAY[
    'tenant.read', 'tenant.update', 'tenant.features',
    'staff.read', 'staff.create', 'staff.update', 'staff.delete',
    'branch.read', 'branch.create', 'branch.update',
    'customer.read', 'customer.create', 'customer.update', 'customer.kyc',
    'scheme.read', 'scheme.create', 'scheme.update', 'scheme.enrol', 'scheme.close',
    'payment.read', 'payment.create', 'payment.refund',
    'rates.read', 'rates.update',
    'digigold.read', 'digigold.trade',
    'catalog.read', 'catalog.create', 'catalog.update',
    'order.read', 'order.update',
    'inventory.read', 'inventory.update',
    'invoice.read', 'invoice.create',
    'accounts.read', 'accounts.post', 'accounts.dayclose',
    'reports.read', 'reports.export',
    'audit.read'
]) AS p
ON CONFLICT (role_id, permission) DO NOTHING;

-- Cashier permissions
INSERT INTO role_permissions (tenant_id, role_id, permission)
SELECT
    '00000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000104',
    p
FROM unnest(ARRAY[
    'customer.read', 'customer.create',
    'scheme.read', 'scheme.enrol',
    'payment.read', 'payment.create',
    'rates.read',
    'invoice.read', 'invoice.create'
]) AS p
ON CONFLICT (role_id, permission) DO NOTHING;

-- 6. Seed Demo Owner Staff
-- BCrypt password for 'Password@123': $2a$10$wK1bBqXm7H5bF4H1nOz1h.Yd2cqv9G28f00qO4v7O0C4H4sE4N4pS
INSERT INTO staff_profiles (
    id, tenant_id, branch_id, code, name, phone, email, designation, password_hash, status
) VALUES (
    '00000000-0000-0000-0000-000000000201',
    '00000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000010',
    'OWNER001',
    'Rajesh Kumar (Owner)',
    '9876543210',
    'owner@demojewellers.com',
    'Managing Partner',
    '$2a$10$vI5TvKSbcaOmeHe3HGmL/OO94JRDi1K4rYJ3TXZczGHdlLt2hnJJy',
    'ACTIVE'
) ON CONFLICT (tenant_id, code) DO NOTHING;

-- Assign OWNER role to Rajesh Kumar
INSERT INTO staff_roles (staff_id, role_id)
VALUES (
    '00000000-0000-0000-0000-000000000201',
    '00000000-0000-0000-0000-000000000101'
) ON CONFLICT (staff_id, role_id) DO NOTHING;

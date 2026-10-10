-- V3: Customer Master, KYC Verification & Customer Timeline
-- AURUM White-Label Jewellery Platform

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- 1. Customers Master Table
CREATE TABLE IF NOT EXISTS customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_code VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(150),
    dob DATE,
    anniversary DATE,
    gender VARCHAR(20) DEFAULT 'PREFER_NOT_TO_SAY', -- MALE, FEMALE, OTHER, PREFER_NOT_TO_SAY
    address_line1 VARCHAR(255),
    address_line2 VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    pincode VARCHAR(20),
    nominee_name VARCHAR(150),
    nominee_relationship VARCHAR(50),
    nominee_phone VARCHAR(20),
    preferred_language VARCHAR(10) DEFAULT 'en',
    referral_code VARCHAR(30) NOT NULL,
    referred_by_code VARCHAR(30),
    branch_id UUID REFERENCES branches(id) ON DELETE SET NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, BLOCKED, MERGED
    merged_into_customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_customers_tenant_phone UNIQUE (tenant_id, phone),
    CONSTRAINT uq_customers_tenant_code UNIQUE (tenant_id, customer_code),
    CONSTRAINT uq_customers_tenant_referral UNIQUE (tenant_id, referral_code)
);

CREATE INDEX IF NOT EXISTS idx_customers_tenant_id ON customers(tenant_id);
CREATE INDEX IF NOT EXISTS idx_customers_phone ON customers(tenant_id, phone);
CREATE INDEX IF NOT EXISTS idx_customers_name_trgm ON customers USING gin (name gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_customers_code ON customers(tenant_id, customer_code);

-- 2. Customer KYC Table
CREATE TABLE IF NOT EXISTS customer_kyc (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    pan_encrypted TEXT,
    pan_masked VARCHAR(20),
    aadhaar_encrypted TEXT,
    aadhaar_masked VARCHAR(20),
    pan_document_url TEXT,
    aadhaar_front_url TEXT,
    aadhaar_back_url TEXT,
    photo_url TEXT,
    address_proof_url TEXT,
    kyc_status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, VERIFIED, REJECTED
    rejection_reason TEXT,
    reviewed_by UUID,
    reviewed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_customer_kyc_customer UNIQUE (tenant_id, customer_id)
);

CREATE INDEX IF NOT EXISTS idx_customer_kyc_tenant ON customer_kyc(tenant_id);
CREATE INDEX IF NOT EXISTS idx_customer_kyc_status ON customer_kyc(tenant_id, kyc_status);

-- 3. Customer Timeline Events (Append-Only Event Stream)
CREATE TABLE IF NOT EXISTS customer_timeline_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    event_type VARCHAR(50) NOT NULL, -- REGISTERED, KYC_SUBMITTED, KYC_VERIFIED, KYC_REJECTED, SCHEME_ENROLLED, PAYMENT_MADE, ORDER_PLACED, PROFILE_UPDATED
    title VARCHAR(200) NOT NULL,
    description TEXT,
    metadata_json JSONB DEFAULT '{}'::jsonb,
    actor_type VARCHAR(20) DEFAULT 'CUSTOMER', -- CUSTOMER, STAFF, SYSTEM
    actor_id UUID,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_customer_timeline_tenant_cust ON customer_timeline_events(tenant_id, customer_id, created_at DESC);

-- Trigger: Prevent UPDATE or DELETE on customer_timeline_events (Append-Only Rule)
CREATE OR REPLACE FUNCTION prevent_timeline_modification() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Customer timeline events are append-only. Modification or deletion is not allowed.';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_prevent_timeline_tamper ON customer_timeline_events;
CREATE TRIGGER trg_prevent_timeline_tamper
BEFORE UPDATE OR DELETE ON customer_timeline_events
FOR EACH ROW EXECUTE FUNCTION prevent_timeline_modification();

-- 4. Enable Row-Level Security on all new tables
ALTER TABLE customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE customer_kyc ENABLE ROW LEVEL SECURITY;
ALTER TABLE customer_timeline_events ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_customers ON customers;
CREATE POLICY tenant_isolation_customers ON customers
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

DROP POLICY IF EXISTS tenant_isolation_customer_kyc ON customer_kyc;
CREATE POLICY tenant_isolation_customer_kyc ON customer_kyc
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

DROP POLICY IF EXISTS tenant_isolation_customer_timeline ON customer_timeline_events;
CREATE POLICY tenant_isolation_customer_timeline ON customer_timeline_events
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

-- 5. Seed Initial Demo Customer for demo-jewellers
INSERT INTO customers (
    id, tenant_id, customer_code, name, phone, email, dob, gender,
    city, state, pincode, nominee_name, nominee_relationship, referral_code, preferred_language, status
)
VALUES (
    '20000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000001',
    'CUST-10001',
    'Suresh Kumar',
    '9876543210',
    'suresh.kumar@example.com',
    '1985-06-15',
    'MALE',
    'Chennai',
    'Tamil Nadu',
    '600017',
    'Lakshmi S.',
    'SPOUSE',
    'AURUM-SURESH10',
    'ta',
    'ACTIVE'
) ON CONFLICT (tenant_id, phone) DO NOTHING;

-- Seed Demo Customer KYC
INSERT INTO customer_kyc (
    id, tenant_id, customer_id, pan_masked, aadhaar_masked, kyc_status, reviewed_at
)
VALUES (
    '21000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    'XXXXXX4321',
    'XXXXXXXX9876',
    'VERIFIED',
    CURRENT_TIMESTAMP
) ON CONFLICT (tenant_id, customer_id) DO NOTHING;

-- Seed Customer Timeline
INSERT INTO customer_timeline_events (
    id, tenant_id, customer_id, event_type, title, description, actor_type
)
VALUES (
    '22000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    'REGISTERED',
    'Account Registered',
    'Customer registered via Mobile App OTP verification',
    'CUSTOMER'
),
(
    '22000000-0000-0000-0000-000000000002',
    '00000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    'KYC_VERIFIED',
    'KYC Documents Verified',
    'PAN and Aadhaar verified by Showroom Branch Manager',
    'STAFF'
) ON CONFLICT (id) DO NOTHING;

-- V7: Phase 6 - Agent Collection Module, Offline Batch Sync, Route Dues & Cash Handover Settlement

-- 1. agent_profiles table
CREATE TABLE IF NOT EXISTS agent_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    staff_id UUID NOT NULL REFERENCES staff_profiles(id) ON DELETE CASCADE,
    assigned_area VARCHAR(100),
    daily_target_paise BIGINT NOT NULL DEFAULT 5000000, -- ₹50,000 target
    commission_rate_bps INT NOT NULL DEFAULT 100, -- 100 bps = 1.0%
    cash_in_hand_paise BIGINT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_agent_staff UNIQUE (tenant_id, staff_id)
);

CREATE INDEX IF NOT EXISTS idx_agent_profiles_tenant_staff ON agent_profiles(tenant_id, staff_id);

ALTER TABLE agent_profiles ENABLE ROW LEVEL SECURITY;
CREATE POLICY agent_profiles_isolation_policy ON agent_profiles
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 2. agent_customer_assignments table
CREATE TABLE IF NOT EXISTS agent_customer_assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    agent_id UUID NOT NULL REFERENCES agent_profiles(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    route_order INT NOT NULL DEFAULT 0,
    preferred_time_slot VARCHAR(50),
    active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_agent_customer UNIQUE (tenant_id, agent_id, customer_id)
);

CREATE INDEX IF NOT EXISTS idx_agent_assignments_tenant_agent ON agent_customer_assignments(tenant_id, agent_id, route_order);

ALTER TABLE agent_customer_assignments ENABLE ROW LEVEL SECURITY;
CREATE POLICY agent_customer_assignments_isolation_policy ON agent_customer_assignments
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 3. agent_cash_handovers table
CREATE TABLE IF NOT EXISTS agent_cash_handovers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    agent_id UUID NOT NULL REFERENCES agent_profiles(id) ON DELETE CASCADE,
    handover_date DATE NOT NULL,
    total_collected_cash_paise BIGINT NOT NULL,
    total_collected_upi_paise BIGINT NOT NULL,
    total_collected_cheque_paise BIGINT NOT NULL,
    cash_handed_over_paise BIGINT NOT NULL,
    variance_paise BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, DISPUTED
    cashier_id UUID REFERENCES staff_profiles(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    remarks TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_handovers_tenant_agent_date ON agent_cash_handovers(tenant_id, agent_id, handover_date);
CREATE INDEX IF NOT EXISTS idx_handovers_tenant_status ON agent_cash_handovers(tenant_id, status);

ALTER TABLE agent_cash_handovers ENABLE ROW LEVEL SECURITY;
CREATE POLICY agent_cash_handovers_isolation_policy ON agent_cash_handovers
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 4. agent_collections table
CREATE TABLE IF NOT EXISTS agent_collections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    agent_id UUID NOT NULL REFERENCES agent_profiles(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    idempotency_key VARCHAR(128) NOT NULL,
    collection_type VARCHAR(30) NOT NULL, -- SCHEME_INSTALMENT, DIGI_GOLD_TOPUP
    enrolment_id UUID REFERENCES scheme_enrolments(id) ON DELETE SET NULL,
    instalment_number INT,
    payment_mode VARCHAR(20) NOT NULL, -- CASH, UPI_QR, CHEQUE
    amount_paise BIGINT NOT NULL,
    metal_grams NUMERIC(12,3),
    rate_paise_per_gram BIGINT,
    receipt_number VARCHAR(64) NOT NULL,
    latitude NUMERIC(10,7),
    longitude NUMERIC(10,7),
    cheque_number VARCHAR(50),
    cheque_bank VARCHAR(100),
    handover_id UUID REFERENCES agent_cash_handovers(id) ON DELETE SET NULL,
    synced_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    collected_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_agent_collection_idempotency UNIQUE (tenant_id, idempotency_key)
);

CREATE INDEX IF NOT EXISTS idx_collections_tenant_agent_time ON agent_collections(tenant_id, agent_id, collected_at DESC);
CREATE INDEX IF NOT EXISTS idx_collections_tenant_customer ON agent_collections(tenant_id, customer_id);

ALTER TABLE agent_collections ENABLE ROW LEVEL SECURITY;
CREATE POLICY agent_collections_isolation_policy ON agent_collections
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 5. agent_collection_visits table
CREATE TABLE IF NOT EXISTS agent_collection_visits (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    agent_id UUID NOT NULL REFERENCES agent_profiles(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    visit_status VARCHAR(30) NOT NULL, -- VISITED_COLLECTED, NOT_AVAILABLE, PROMISE_TO_PAY, REFUSED
    promise_date DATE,
    remarks TEXT,
    latitude NUMERIC(10,7),
    longitude NUMERIC(10,7),
    visited_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_visits_tenant_agent_time ON agent_collection_visits(tenant_id, agent_id, visited_at DESC);

ALTER TABLE agent_collection_visits ENABLE ROW LEVEL SECURITY;
CREATE POLICY agent_collection_visits_isolation_policy ON agent_collection_visits
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

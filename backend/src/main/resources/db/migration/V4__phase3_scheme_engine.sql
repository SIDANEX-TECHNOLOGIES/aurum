-- V4: Gold Savings Schemes (Chit) Engine & Append-Only Ledger
-- AURUM White-Label Jewellery Platform

-- 1. Scheme Master (Unlimited plans per tenant)
CREATE TABLE IF NOT EXISTS scheme_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    code VARCHAR(50) NOT NULL,
    description TEXT,
    plan_type VARCHAR(30) NOT NULL, -- AMOUNT_FIXED, AMOUNT_FLEXIBLE, WEIGHT_ACCUMULATION
    metal VARCHAR(20) NOT NULL DEFAULT 'GOLD', -- GOLD, SILVER
    duration_months INT NOT NULL,
    instalment_amount_paise BIGINT,
    min_amount_paise BIGINT,
    max_amount_paise BIGINT,
    due_day_rule VARCHAR(30) DEFAULT 'JOIN_DATE_ANNIVERSARY', -- FIXED_DAY, JOIN_DATE_ANNIVERSARY
    fixed_due_day INT DEFAULT 10,
    grace_days INT DEFAULT 7,
    late_fee_rule VARCHAR(30) DEFAULT 'NONE', -- NONE, FLAT_AMOUNT, PERCENTAGE_PER_MONTH
    late_fee_value BIGINT DEFAULT 0,
    bonus_rule VARCHAR(50) DEFAULT 'JEWELLER_PAYS_LAST_INSTALMENT', -- JEWELLER_PAYS_LAST_INSTALMENT, PERCENTAGE_OF_TOTAL, MAKING_CHARGE_WAIVER, NONE
    bonus_value BIGINT DEFAULT 0,
    maturity_benefit_type VARCHAR(30) DEFAULT 'VOUCHER', -- VOUCHER, GOLD_WEIGHT, DISCOUNT_ON_MAKING
    min_enrolments INT DEFAULT 1,
    max_enrolments INT,
    joining_start_date DATE,
    joining_end_date DATE,
    terms_and_conditions TEXT,
    active BOOLEAN DEFAULT TRUE,
    branch_applicability JSONB DEFAULT '[]'::jsonb,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_scheme_plans_tenant_code UNIQUE (tenant_id, code)
);

CREATE INDEX IF NOT EXISTS idx_scheme_plans_tenant ON scheme_plans(tenant_id);
CREATE INDEX IF NOT EXISTS idx_scheme_plans_active ON scheme_plans(tenant_id, active);

-- 2. Scheme Enrolments (Customer Chit Accounts)
CREATE TABLE IF NOT EXISTS scheme_enrolments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    enrolment_number VARCHAR(50) NOT NULL,
    scheme_plan_id UUID NOT NULL REFERENCES scheme_plans(id) ON DELETE RESTRICT,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE RESTRICT,
    branch_id UUID REFERENCES branches(id) ON DELETE SET NULL,
    start_date DATE NOT NULL,
    maturity_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, MATURED, REDEEMED, PREMATURE_CLOSURE, DEFAULTED
    monthly_commitment_paise BIGINT NOT NULL,
    total_paid_paise BIGINT DEFAULT 0,
    total_weight_grams NUMERIC(12,3) DEFAULT 0.000,
    bonus_earned_paise BIGINT DEFAULT 0,
    nominee_name VARCHAR(150),
    nominee_relationship VARCHAR(50),
    nominee_phone VARCHAR(20),
    joining_fee_paise BIGINT DEFAULT 0,
    closed_at TIMESTAMP WITH TIME ZONE,
    closing_reason TEXT,
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_scheme_enrolments_number UNIQUE (tenant_id, enrolment_number)
);

CREATE INDEX IF NOT EXISTS idx_scheme_enrolments_tenant_cust ON scheme_enrolments(tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_scheme_enrolments_status ON scheme_enrolments(tenant_id, status);

-- 3. Scheme Instalment Schedules
CREATE TABLE IF NOT EXISTS scheme_instalment_schedules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    enrolment_id UUID NOT NULL REFERENCES scheme_enrolments(id) ON DELETE CASCADE,
    instalment_number INT NOT NULL,
    due_date DATE NOT NULL,
    grace_period_end_date DATE NOT NULL,
    expected_amount_paise BIGINT NOT NULL,
    paid_amount_paise BIGINT DEFAULT 0,
    paid_weight_grams NUMERIC(12,3) DEFAULT 0.000,
    metal_rate_paise_per_gram BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, PAID, OVERDUE, WAIVED, PARTIALLY_PAID
    paid_at TIMESTAMP WITH TIME ZONE,
    late_fee_assessed_paise BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_scheme_schedules_enrolment_num UNIQUE (enrolment_id, instalment_number)
);

CREATE INDEX IF NOT EXISTS idx_scheme_schedules_tenant_enrol ON scheme_instalment_schedules(tenant_id, enrolment_id);
CREATE INDEX IF NOT EXISTS idx_scheme_schedules_due_date ON scheme_instalment_schedules(tenant_id, due_date, status);

-- 4. Append-Only Scheme Ledger Entry (DOUBLE-ENTRY STYLE LEDGER)
CREATE TABLE IF NOT EXISTS scheme_ledger_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    enrolment_id UUID NOT NULL REFERENCES scheme_enrolments(id) ON DELETE RESTRICT,
    entry_number BIGINT NOT NULL,
    entry_type VARCHAR(30) NOT NULL, -- ENROLMENT, INSTALMENT_DUE, PAYMENT, LATE_FEE, BONUS, ADJUSTMENT, CLOSURE, REDEMPTION
    amount_paise BIGINT NOT NULL DEFAULT 0,
    metal_weight_grams NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    metal_rate_paise_per_gram BIGINT DEFAULT 0,
    running_balance_paise BIGINT NOT NULL DEFAULT 0,
    running_balance_grams NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    reference_id VARCHAR(100),
    narration TEXT,
    actor_type VARCHAR(20) DEFAULT 'SYSTEM',
    actor_id UUID,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_scheme_ledger_tenant_enrol ON scheme_ledger_entry(tenant_id, enrolment_id, entry_number);

-- DB Trigger: Prevent Modification or Deletion on scheme_ledger_entry (Append-Only Rule)
CREATE OR REPLACE FUNCTION prevent_scheme_ledger_modification() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'scheme_ledger_entry is append-only. UPDATE and DELETE actions are forbidden.';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_prevent_scheme_ledger_tamper ON scheme_ledger_entry;
CREATE TRIGGER trg_prevent_scheme_ledger_tamper
BEFORE UPDATE OR DELETE ON scheme_ledger_entry
FOR EACH ROW EXECUTE FUNCTION prevent_scheme_ledger_modification();

-- 5. Redemption Vouchers
CREATE TABLE IF NOT EXISTS redemption_vouchers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    voucher_code VARCHAR(50) NOT NULL,
    enrolment_id UUID NOT NULL REFERENCES scheme_enrolments(id) ON DELETE RESTRICT,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE RESTRICT,
    benefit_type VARCHAR(30) NOT NULL, -- VOUCHER, GOLD_WEIGHT, DISCOUNT_ON_MAKING
    voucher_amount_paise BIGINT DEFAULT 0,
    gold_weight_grams NUMERIC(12,3) DEFAULT 0.000,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_APPROVAL', -- PENDING_APPROVAL, ACTIVE, CONSUMED, EXPIRED, CANCELLED
    qr_verification_token VARCHAR(100) NOT NULL,
    requested_fulfillment VARCHAR(30) DEFAULT 'STORE_PICKUP', -- STORE_PICKUP, HOME_DELIVERY, DIGITAL_VOUCHER
    approved_by UUID,
    approved_at TIMESTAMP WITH TIME ZONE,
    consumed_at TIMESTAMP WITH TIME ZONE,
    consumed_at_branch_id UUID REFERENCES branches(id) ON DELETE SET NULL,
    consumed_by_staff_id UUID,
    expiry_date DATE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_redemption_vouchers_tenant_code UNIQUE (tenant_id, voucher_code)
);

CREATE INDEX IF NOT EXISTS idx_redemption_vouchers_tenant ON redemption_vouchers(tenant_id);
CREATE INDEX IF NOT EXISTS idx_redemption_vouchers_token ON redemption_vouchers(tenant_id, qr_verification_token);

-- 6. Enable Row-Level Security
ALTER TABLE scheme_plans ENABLE ROW LEVEL SECURITY;
ALTER TABLE scheme_enrolments ENABLE ROW LEVEL SECURITY;
ALTER TABLE scheme_instalment_schedules ENABLE ROW LEVEL SECURITY;
ALTER TABLE scheme_ledger_entry ENABLE ROW LEVEL SECURITY;
ALTER TABLE redemption_vouchers ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_scheme_plans ON scheme_plans;
CREATE POLICY tenant_isolation_scheme_plans ON scheme_plans
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

DROP POLICY IF EXISTS tenant_isolation_scheme_enrolments ON scheme_enrolments;
CREATE POLICY tenant_isolation_scheme_enrolments ON scheme_enrolments
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

DROP POLICY IF EXISTS tenant_isolation_scheme_schedules ON scheme_instalment_schedules;
CREATE POLICY tenant_isolation_scheme_schedules ON scheme_instalment_schedules
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

DROP POLICY IF EXISTS tenant_isolation_scheme_ledger ON scheme_ledger_entry;
CREATE POLICY tenant_isolation_scheme_ledger ON scheme_ledger_entry
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

DROP POLICY IF EXISTS tenant_isolation_redemption_vouchers ON redemption_vouchers;
CREATE POLICY tenant_isolation_redemption_vouchers ON redemption_vouchers
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

-- 7. Seed Initial Plans for Demo Jewellers (11-Month Fixed Plan & Weight-Based Accumulation)
INSERT INTO scheme_plans (
    id, tenant_id, name, code, description, plan_type, metal, duration_months,
    instalment_amount_paise, due_day_rule, fixed_due_day, grace_days, late_fee_rule,
    bonus_rule, bonus_value, maturity_benefit_type, terms_and_conditions, active
)
VALUES (
    '30000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000001',
    'Swarna Nidhi 11-Month Gold Scheme',
    'SWARNA-11M',
    'Pay 11 monthly instalments of ₹5,000. Jeweller contributes the 12th month instalment bonus on maturity + 100% Wastage (VA) discount on gold jewellery purchase.',
    'AMOUNT_FIXED',
    'GOLD',
    11,
    500000, -- ₹5,000.00
    'JOIN_DATE_ANNIVERSARY',
    10,
    7,
    'NONE',
    'JEWELLER_PAYS_LAST_INSTALMENT',
    500000,
    'VOUCHER',
    '1. Valid for 22KT / 24KT Gold jewellery purchase only.\n2. No cash refund.\n3. Instalments must be paid without default to earn jeweller bonus.',
    TRUE
),
(
    '30000000-0000-0000-0000-000000000002',
    '00000000-0000-0000-0000-000000000001',
    'Dhanavriddhi Gold Weight Accumulation',
    'DHANAVRIDDHI-WT',
    'Monthly flexible savings of ₹2,000 to ₹1,00,000 converted into pure 22KT gold weight on the day of payment at live board rates. Complete protection from gold price hikes.',
    'WEIGHT_ACCUMULATION',
    'GOLD',
    11,
    NULL,
    'JOIN_DATE_ANNIVERSARY',
    10,
    7,
    'NONE',
    'MAKING_CHARGE_WAIVER',
    0,
    'GOLD_WEIGHT',
    '1. Gold weight is credited at the live gold rate published on payment date.\n2. Redeem accumulated grams for plain gold jewellery with zero wastage.',
    TRUE
) ON CONFLICT (tenant_id, code) DO NOTHING;

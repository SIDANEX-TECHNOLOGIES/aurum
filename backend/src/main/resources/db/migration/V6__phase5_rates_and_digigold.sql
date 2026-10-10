-- V6: Phase 5 - Gold/Silver Rates, Alerts, Digi Gold & Silver, Wallet Ledger & SIP

-- 1. metal_rates table (Time-series rate ticks)
CREATE TABLE IF NOT EXISTS metal_rates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    metal VARCHAR(30) NOT NULL, -- GOLD, SILVER, PLATINUM
    purity VARCHAR(20) NOT NULL, -- 24K, 22K, 18K, 999, 925
    buy_rate_paise BIGINT NOT NULL, -- rate at which shop buys from customer (paise/gram)
    sell_rate_paise BIGINT NOT NULL, -- rate at which shop sells to customer (paise/gram)
    source VARCHAR(50) NOT NULL DEFAULT 'MANUAL', -- MANUAL, API, MOCK
    effective_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_metal_rates_tenant_metal_purity ON metal_rates(tenant_id, metal, purity, effective_at DESC);
CREATE INDEX IF NOT EXISTS idx_metal_rates_tenant_effective ON metal_rates(tenant_id, effective_at DESC);

ALTER TABLE metal_rates ENABLE ROW LEVEL SECURITY;
CREATE POLICY metal_rates_isolation_policy ON metal_rates
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 2. rate_alerts table (Customer target rate notifications)
CREATE TABLE IF NOT EXISTS rate_alerts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    metal VARCHAR(30) NOT NULL, -- GOLD, SILVER
    purity VARCHAR(20) NOT NULL, -- 24K, 22K, 18K, 999
    target_rate_paise BIGINT NOT NULL,
    direction VARCHAR(20) NOT NULL, -- ABOVE, BELOW
    channel VARCHAR(30) NOT NULL DEFAULT 'IN_APP', -- IN_APP, SMS, WHATSAPP, PUSH
    is_active BOOLEAN NOT NULL DEFAULT true,
    is_repeating BOOLEAN NOT NULL DEFAULT false,
    triggered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_rate_alerts_tenant_customer ON rate_alerts(tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_rate_alerts_tenant_active ON rate_alerts(tenant_id, is_active, metal, purity);

ALTER TABLE rate_alerts ENABLE ROW LEVEL SECURITY;
CREATE POLICY rate_alerts_isolation_policy ON rate_alerts
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 3. customer_metal_wallets table (Customer gold & silver balance in grams)
CREATE TABLE IF NOT EXISTS customer_metal_wallets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    gold_balance_grams NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    silver_balance_grams NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    disclaimer_accepted BOOLEAN NOT NULL DEFAULT false,
    disclaimer_accepted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_customer_metal_wallet UNIQUE (tenant_id, customer_id),
    CONSTRAINT chk_gold_balance_non_negative CHECK (gold_balance_grams >= 0),
    CONSTRAINT chk_silver_balance_non_negative CHECK (silver_balance_grams >= 0)
);

CREATE INDEX IF NOT EXISTS idx_metal_wallets_tenant_customer ON customer_metal_wallets(tenant_id, customer_id);

ALTER TABLE customer_metal_wallets ENABLE ROW LEVEL SECURITY;
CREATE POLICY customer_metal_wallets_isolation_policy ON customer_metal_wallets
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 4. wallet_ledger table (Append-only immutable audit trail for metal transactions)
CREATE TABLE IF NOT EXISTS wallet_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    wallet_id UUID NOT NULL REFERENCES customer_metal_wallets(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    metal VARCHAR(30) NOT NULL, -- GOLD, SILVER
    entry_type VARCHAR(30) NOT NULL, -- BUY, SELL, SIP, BONUS, DELIVERY, TRANSFER_IN, TRANSFER_OUT
    amount_grams NUMERIC(12,3) NOT NULL, -- positive for credit, negative for debit
    rate_paise_per_gram BIGINT NOT NULL,
    total_paise BIGINT NOT NULL,
    balance_after_grams NUMERIC(12,3) NOT NULL,
    reference_id VARCHAR(100),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_wallet_ledger_tenant_customer ON wallet_ledger(tenant_id, customer_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_wallet_ledger_tenant_wallet ON wallet_ledger(tenant_id, wallet_id);

ALTER TABLE wallet_ledger ENABLE ROW LEVEL SECURITY;
CREATE POLICY wallet_ledger_isolation_policy ON wallet_ledger
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- Trigger: prevent updates or deletes on wallet_ledger (Append-only invariant)
CREATE OR REPLACE FUNCTION prevent_wallet_ledger_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Updates and deletions are strictly prohibited on wallet_ledger';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_prevent_wallet_ledger_mod ON wallet_ledger;
CREATE TRIGGER trg_prevent_wallet_ledger_mod
    BEFORE UPDATE OR DELETE ON wallet_ledger
    FOR EACH ROW
    EXECUTE FUNCTION prevent_wallet_ledger_modification();

-- 5. digi_gold_sips table (Systematic Investment Plans)
CREATE TABLE IF NOT EXISTS digi_gold_sips (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    metal VARCHAR(30) NOT NULL DEFAULT 'GOLD', -- GOLD, SILVER
    amount_paise BIGINT NOT NULL,
    frequency VARCHAR(20) NOT NULL, -- DAILY, WEEKLY, MONTHLY
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, PAUSED, CANCELLED
    next_run_date DATE NOT NULL,
    total_invested_paise BIGINT NOT NULL DEFAULT 0,
    total_grams_accumulated NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    executions_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_digi_gold_sips_tenant_customer ON digi_gold_sips(tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_digi_gold_sips_tenant_status_date ON digi_gold_sips(tenant_id, status, next_run_date);

ALTER TABLE digi_gold_sips ENABLE ROW LEVEL SECURITY;
CREATE POLICY digi_gold_sips_isolation_policy ON digi_gold_sips
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 6. digi_gold_sell_payouts table (Sell payouts with review queue)
CREATE TABLE IF NOT EXISTS digi_gold_sell_payouts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    metal VARCHAR(30) NOT NULL,
    grams NUMERIC(12,3) NOT NULL,
    rate_paise_per_gram BIGINT NOT NULL,
    amount_paise BIGINT NOT NULL,
    payout_channel VARCHAR(30) NOT NULL, -- UPI, BANK_TRANSFER
    payout_details VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, PROCESSED, REJECTED
    reference_id VARCHAR(100),
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    rejection_reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_sell_payouts_tenant_customer ON digi_gold_sell_payouts(tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_sell_payouts_tenant_status ON digi_gold_sell_payouts(tenant_id, status);

ALTER TABLE digi_gold_sell_payouts ENABLE ROW LEVEL SECURITY;
CREATE POLICY digi_gold_sell_payouts_isolation_policy ON digi_gold_sell_payouts
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 7. Seed Initial Rates for Demo Jewellers
DO $$
DECLARE
    v_tenant_id UUID;
BEGIN
    SELECT id INTO v_tenant_id FROM tenants WHERE code = 'demo-jewellers' LIMIT 1;
    IF v_tenant_id IS NOT NULL THEN
        -- Gold 24K (Sell 7450 / Buy 7250 per gram)
        INSERT INTO metal_rates (tenant_id, metal, purity, sell_rate_paise, buy_rate_paise, source, created_by)
        VALUES (v_tenant_id, 'GOLD', '24K', 745000, 725000, 'MANUAL', 'system-init');

        -- Gold 22K (Sell 6850 / Buy 6650 per gram)
        INSERT INTO metal_rates (tenant_id, metal, purity, sell_rate_paise, buy_rate_paise, source, created_by)
        VALUES (v_tenant_id, 'GOLD', '22K', 685000, 665000, 'MANUAL', 'system-init');

        -- Gold 18K (Sell 5600 / Buy 5400 per gram)
        INSERT INTO metal_rates (tenant_id, metal, purity, sell_rate_paise, buy_rate_paise, source, created_by)
        VALUES (v_tenant_id, 'GOLD', '18K', 560000, 540000, 'MANUAL', 'system-init');

        -- Silver 999 (Sell 94.50 / Buy 90.00 per gram)
        INSERT INTO metal_rates (tenant_id, metal, purity, sell_rate_paise, buy_rate_paise, source, created_by)
        VALUES (v_tenant_id, 'SILVER', '999', 9450, 9000, 'MANUAL', 'system-init');

        -- Silver 925 (Sell 87.50 / Buy 83.00 per gram)
        INSERT INTO metal_rates (tenant_id, metal, purity, sell_rate_paise, buy_rate_paise, source, created_by)
        VALUES (v_tenant_id, 'SILVER', '925', 8750, 8300, 'MANUAL', 'system-init');
    END IF;
END $$;

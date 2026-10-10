-- ============================================================================
-- Phase 8: Loyalty & Referrals Engine: Tiers, Append-Only Points Ledger,
-- Referral Tree, Reward Catalog & Gamified Scratch Cards
-- ============================================================================

-- 1. Loyalty Tiers Master Table
CREATE TABLE IF NOT EXISTS loyalty_tiers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    tier_code VARCHAR(30) NOT NULL,
    tier_name VARCHAR(100) NOT NULL,
    min_points_required BIGINT NOT NULL DEFAULT 0,
    points_multiplier NUMERIC(4,2) NOT NULL DEFAULT 1.00,
    perks_description TEXT,
    badge_color VARCHAR(30) DEFAULT '#CD7F32',
    display_order INT DEFAULT 1,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_loyalty_tiers_tenant_code UNIQUE (tenant_id, tier_code)
);

CREATE INDEX IF NOT EXISTS idx_loyalty_tiers_lookup ON loyalty_tiers(tenant_id, tier_code);

-- 2. Customer Loyalty Accounts (Current balance, lifetime stats, tier)
CREATE TABLE IF NOT EXISTS customer_loyalty_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    current_tier_id UUID REFERENCES loyalty_tiers(id) ON DELETE SET NULL,
    total_points_balance BIGINT NOT NULL DEFAULT 0 CHECK (total_points_balance >= 0),
    lifetime_points_earned BIGINT NOT NULL DEFAULT 0,
    lifetime_points_redeemed BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_customer_loyalty_account UNIQUE (tenant_id, customer_id)
);

CREATE INDEX IF NOT EXISTS idx_customer_loyalty_accounts_lookup ON customer_loyalty_accounts(tenant_id, customer_id);

-- 3. Points Ledger (Append-Only Immutable Ledger)
CREATE TABLE IF NOT EXISTS points_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    entry_type VARCHAR(30) NOT NULL, -- EARN, REDEEM, EXPIRE, BONUS, ADJUSTMENT
    points BIGINT NOT NULL,           -- Positive for credits, negative for debits
    balance_after BIGINT NOT NULL,
    source_reference_type VARCHAR(50), -- SCHEME_INSTALMENT, DIGI_GOLD_BUY, REFERRAL_BONUS, SIGNUP_BONUS, SCRATCH_CARD, MANUAL_ADJUSTMENT, REWARD_REDEMPTION
    source_reference_id VARCHAR(100),
    description VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_points_ledger_customer ON points_ledger(tenant_id, customer_id, created_at DESC);

-- Trigger to guarantee points_ledger immutability (Rule 7)
CREATE OR REPLACE FUNCTION prevent_points_ledger_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'points_ledger entries are append-only and cannot be updated or deleted';
END;
$$ LANGUAGE plpgsql;

DO $$ BEGIN
    DROP TRIGGER IF EXISTS trg_prevent_points_ledger_update ON points_ledger;
    CREATE TRIGGER trg_prevent_points_ledger_update
        BEFORE UPDATE OR DELETE ON points_ledger
        FOR EACH ROW
        EXECUTE FUNCTION prevent_points_ledger_modification();
END $$;

-- 4. Referral Tree (Multi-level referral tracking and reward distribution)
CREATE TABLE IF NOT EXISTS referral_tree (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    referrer_customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    referee_customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    referral_code_used VARCHAR(30) NOT NULL,
    level INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED', -- REGISTERED, QUALIFIED, REWARDED
    referrer_reward_points BIGINT DEFAULT 0,
    referee_reward_points BIGINT DEFAULT 0,
    qualified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_referral_tree_tenant_referee UNIQUE (tenant_id, referee_customer_id)
);

CREATE INDEX IF NOT EXISTS idx_referral_tree_referrer ON referral_tree(tenant_id, referrer_customer_id);

-- 5. Reward Catalog
CREATE TABLE IF NOT EXISTS reward_catalog (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    reward_code VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    category VARCHAR(50) NOT NULL DEFAULT 'VOUCHER', -- VOUCHER, GIFT_ITEM, DISCOUNT, MAKING_CHARGE_OFF
    points_cost BIGINT NOT NULL,
    reward_value_paise BIGINT NOT NULL DEFAULT 0,
    min_bill_amount_paise BIGINT NOT NULL DEFAULT 0,
    validity_days INT NOT NULL DEFAULT 30,
    stock_quantity INT DEFAULT -1, -- -1 for unlimited digital rewards
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_reward_catalog_tenant_code UNIQUE (tenant_id, reward_code)
);

CREATE INDEX IF NOT EXISTS idx_reward_catalog_lookup ON reward_catalog(tenant_id, reward_code);

-- 6. Customer Reward Vouchers (Claimed/Redeemed Vouchers)
CREATE TABLE IF NOT EXISTS customer_reward_vouchers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    reward_catalog_id UUID NOT NULL REFERENCES reward_catalog(id) ON DELETE CASCADE,
    voucher_code VARCHAR(50) NOT NULL,
    points_spent BIGINT NOT NULL,
    discount_amount_paise BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, REDEEMED, EXPIRED
    valid_until TIMESTAMPTZ NOT NULL,
    redeemed_at TIMESTAMPTZ,
    redeemed_bill_ref VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_customer_reward_vouchers_code UNIQUE (tenant_id, voucher_code)
);

CREATE INDEX IF NOT EXISTS idx_customer_reward_vouchers ON customer_reward_vouchers(tenant_id, customer_id, status);

-- 7. Gamified Digital Scratch Cards
CREATE TABLE IF NOT EXISTS scratch_cards (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    card_title VARCHAR(150) NOT NULL,
    trigger_event VARCHAR(50) NOT NULL, -- TIMELY_INSTALMENT, REFERRAL_JOINED, DIGI_GOLD_FIRST_PURCHASE, FESTIVAL_GIFT
    points_reward BIGINT NOT NULL DEFAULT 0,
    is_scratched BOOLEAN NOT NULL DEFAULT FALSE,
    scratched_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_scratch_cards_customer ON scratch_cards(tenant_id, customer_id, is_scratched);

-- 8. Enable Row-Level Security (RLS) on all Phase 8 tables (Rule 1)
ALTER TABLE loyalty_tiers ENABLE ROW LEVEL SECURITY;
ALTER TABLE customer_loyalty_accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE points_ledger ENABLE ROW LEVEL SECURITY;
ALTER TABLE referral_tree ENABLE ROW LEVEL SECURITY;
ALTER TABLE reward_catalog ENABLE ROW LEVEL SECURITY;
ALTER TABLE customer_reward_vouchers ENABLE ROW LEVEL SECURITY;
ALTER TABLE scratch_cards ENABLE ROW LEVEL SECURITY;

DO $$ BEGIN
    DROP POLICY IF EXISTS loyalty_tiers_tenant_isolation ON loyalty_tiers;
    CREATE POLICY loyalty_tiers_tenant_isolation ON loyalty_tiers
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS cust_loyalty_acc_tenant_isolation ON customer_loyalty_accounts;
    CREATE POLICY cust_loyalty_acc_tenant_isolation ON customer_loyalty_accounts
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS points_ledger_tenant_isolation ON points_ledger;
    CREATE POLICY points_ledger_tenant_isolation ON points_ledger
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS referral_tree_tenant_isolation ON referral_tree;
    CREATE POLICY referral_tree_tenant_isolation ON referral_tree
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS reward_catalog_tenant_isolation ON reward_catalog;
    CREATE POLICY reward_catalog_tenant_isolation ON reward_catalog
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS cust_reward_vouchers_tenant_isolation ON customer_reward_vouchers;
    CREATE POLICY cust_reward_vouchers_tenant_isolation ON customer_reward_vouchers
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS scratch_cards_tenant_isolation ON scratch_cards;
    CREATE POLICY scratch_cards_tenant_isolation ON scratch_cards
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
END $$;

-- 9. Pre-seed Default Tiers & Reward Catalog for Demo Jewellers
DO $$
DECLARE
    v_demo_tenant_id UUID;
    v_bronze_id UUID;
    v_silver_id UUID;
    v_gold_id UUID;
    v_platinum_id UUID;
BEGIN
    SELECT id INTO v_demo_tenant_id FROM tenants WHERE code = 'demo-jewellers' LIMIT 1;
    IF v_demo_tenant_id IS NOT NULL THEN
        -- Seed Default Loyalty Tiers
        INSERT INTO loyalty_tiers (id, tenant_id, tier_code, tier_name, min_points_required, points_multiplier, perks_description, badge_color, display_order)
        VALUES 
        ('a0000000-0000-0000-0000-000000000001', v_demo_tenant_id, 'BRONZE', 'Bronze Club', 0, 1.00, '1x Points on chit payments & store purchases, birthday wishes', '#CD7F32', 1),
        ('a0000000-0000-0000-0000-000000000002', v_demo_tenant_id, 'SILVER', 'Silver Elite', 1000, 1.25, '1.25x Points, 5% making charge discount on silver, priority billing', '#C0C0C0', 2),
        ('a0000000-0000-0000-0000-000000000003', v_demo_tenant_id, 'GOLD', 'Gold Sovereign', 5000, 1.50, '1.50x Points, 10% making charge discount on gold, free annual jewellery cleaning, festive gift box', '#FFD700', 3),
        ('a0000000-0000-0000-0000-000000000004', v_demo_tenant_id, 'PLATINUM', 'Platinum Crown', 15000, 2.00, '2.00x Points, 15% making charge discount, VIP lounge access, zero making charge on gold coins, personal stylist', '#E5E4E2', 4)
        ON CONFLICT (tenant_id, tier_code) DO NOTHING;

        -- Seed Default Reward Catalog Items
        INSERT INTO reward_catalog (tenant_id, reward_code, title, description, category, points_cost, reward_value_paise, min_bill_amount_paise, validity_days, stock_quantity)
        VALUES
        (v_demo_tenant_id, 'REW-CHIT-250', '₹250 Chit Instalment Waiver', 'Instant ₹250 discount on your upcoming monthly gold chit instalment payment.', 'VOUCHER', 500, 25000, 200000, 60, -1),
        (v_demo_tenant_id, 'REW-STORE-500', '₹500 Jewellery Gift Voucher', 'Flat ₹500 off on gold or diamond jewellery purchases above ₹10,000.', 'VOUCHER', 1000, 50000, 1000000, 90, -1),
        (v_demo_tenant_id, 'REW-SILVER-COIN', '10g Pure 999 Silver Coin', 'Complimentary 10g 999 Fine Silver Coin with hallmark certification.', 'GIFT_ITEM', 2500, 100000, 0, 45, 50),
        (v_demo_tenant_id, 'REW-FREE-MC', '100% Free Making Charges Voucher', 'Zero making charges on one purchase up to 8 grams of 22K gold jewellery.', 'MAKING_CHARGE_OFF', 4000, 300000, 2500000, 60, 25)
        ON CONFLICT (tenant_id, reward_code) DO NOTHING;
    END IF;
END $$;

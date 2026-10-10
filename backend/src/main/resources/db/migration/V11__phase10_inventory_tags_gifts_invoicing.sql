-- V11__phase10_inventory_tags_gifts_invoicing.sql
-- Physical Inventory, Tag Printing, Gift Stock, and GST Invoicing Engine

-- 1. Physical Stock Items (Unique pieces with Barcode/RFID and HUID)
CREATE TABLE IF NOT EXISTS stock_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    branch_id UUID REFERENCES branches(id) ON DELETE SET NULL,
    product_id UUID REFERENCES products(id) ON DELETE RESTRICT,
    tag_no VARCHAR(50) NOT NULL,
    rfid_epc VARCHAR(100),
    huid VARCHAR(20), -- 6-character Hallmark Unique Identification (e.g. 'HUID91')
    metal VARCHAR(20) NOT NULL, -- GOLD, SILVER, PLATINUM
    purity VARCHAR(30) NOT NULL, -- 22K, 24K, 18K, 999
    gross_weight_grams NUMERIC(12,3) NOT NULL,
    stone_weight_grams NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    net_weight_grams NUMERIC(12,3) NOT NULL,
    stone_price_paise BIGINT NOT NULL DEFAULT 0,
    making_charge_type VARCHAR(30) NOT NULL DEFAULT 'PERCENTAGE', -- PERCENTAGE, PER_GRAM, FLAT_AMOUNT
    making_charge_value NUMERIC(10,2) NOT NULL DEFAULT 12.00,
    cost_price_paise BIGINT NOT NULL DEFAULT 0,
    location_counter VARCHAR(50) DEFAULT 'MAIN_COUNTER',
    status VARCHAR(30) NOT NULL DEFAULT 'IN_STOCK', -- IN_STOCK, SOLD, RESERVED, ON_APPROVAL, REPAIR, IN_TRANSIT
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_stock_items_tenant_tag UNIQUE (tenant_id, tag_no)
);

CREATE INDEX IF NOT EXISTS idx_stock_items_tenant_status ON stock_items(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_stock_items_tenant_huid ON stock_items(tenant_id, huid);
CREATE INDEX IF NOT EXISTS idx_stock_items_tenant_branch ON stock_items(tenant_id, branch_id);

-- 2. Append-Only Stock Movements (Rule 7)
CREATE TABLE IF NOT EXISTS stock_movements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    stock_item_id UUID NOT NULL REFERENCES stock_items(id) ON DELETE RESTRICT,
    branch_id UUID REFERENCES branches(id) ON DELETE SET NULL,
    movement_type VARCHAR(30) NOT NULL, -- PURCHASE_INWARD, SALE_OUTWARD, BRANCH_TRANSFER, ADJUSTMENT, RETURN, REPAIR_OUT, REPAIR_IN
    net_weight_grams NUMERIC(12,3) NOT NULL,
    quantity INTEGER NOT NULL DEFAULT 1,
    reference_type VARCHAR(50), -- INVOICE, TRANSFER, AUDIT, MANUAL
    reference_id UUID,
    remarks TEXT,
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_stock_movements_tenant ON stock_movements(tenant_id);
CREATE INDEX IF NOT EXISTS idx_stock_movements_item ON stock_movements(stock_item_id);

-- Prevent UPDATE or DELETE on stock_movements via trigger
CREATE OR REPLACE FUNCTION prevent_stock_movement_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Modifications (UPDATE or DELETE) to append-only stock_movements are strictly prohibited!';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_prevent_stock_movement_mod ON stock_movements;
CREATE TRIGGER trg_prevent_stock_movement_mod
BEFORE UPDATE OR DELETE ON stock_movements
FOR EACH ROW EXECUTE FUNCTION prevent_stock_movement_modification();

-- 3. Gift Inventory Master & Gift Issue Ledger
CREATE TABLE IF NOT EXISTS gift_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    gift_code VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    cost_paise BIGINT NOT NULL DEFAULT 0,
    stock_quantity INTEGER NOT NULL DEFAULT 0,
    reorder_level INTEGER NOT NULL DEFAULT 5,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_gift_items_tenant_code UNIQUE (tenant_id, gift_code)
);

CREATE TABLE IF NOT EXISTS gift_issues (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    gift_item_id UUID NOT NULL REFERENCES gift_items(id) ON DELETE RESTRICT,
    receipt_no VARCHAR(50) NOT NULL,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    recipient_name VARCHAR(150) NOT NULL,
    recipient_phone VARCHAR(20),
    staff_id UUID,
    reason VARCHAR(50) NOT NULL, -- SCHEME_MATURITY, REFERRAL_REWARD, FESTIVAL_GIFT, STAFF_APPRECIATION, PROMOTIONAL
    quantity INTEGER NOT NULL DEFAULT 1,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_gift_issues_tenant_receipt UNIQUE (tenant_id, receipt_no)
);

CREATE INDEX IF NOT EXISTS idx_gift_issues_tenant ON gift_issues(tenant_id);

-- 4. Gap-Free Invoice Sequences per Branch and Financial Year
CREATE TABLE IF NOT EXISTS invoice_sequences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    branch_id UUID NOT NULL REFERENCES branches(id) ON DELETE CASCADE,
    financial_year VARCHAR(10) NOT NULL, -- e.g. '2026-27'
    sequence_type VARCHAR(20) NOT NULL DEFAULT 'TAX_INVOICE', -- TAX_INVOICE, CREDIT_NOTE
    last_sequence_number BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_invoice_sequences_scope UNIQUE (tenant_id, branch_id, financial_year, sequence_type)
);

-- 5. Invoices (B2C & B2B GST Tax Invoices)
CREATE TABLE IF NOT EXISTS invoices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    branch_id UUID REFERENCES branches(id) ON DELETE SET NULL,
    invoice_number VARCHAR(60) NOT NULL,
    invoice_date DATE NOT NULL,
    financial_year VARCHAR(10) NOT NULL,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    customer_name VARCHAR(150) NOT NULL,
    customer_phone VARCHAR(20) NOT NULL,
    customer_address TEXT,
    customer_state_code VARCHAR(5) NOT NULL DEFAULT '33', -- Tamil Nadu = '33'
    customer_gstin VARCHAR(20),
    store_state_code VARCHAR(5) NOT NULL DEFAULT '33',
    is_interstate BOOLEAN NOT NULL DEFAULT FALSE,
    gross_metal_value_paise BIGINT NOT NULL DEFAULT 0,
    total_making_charges_paise BIGINT NOT NULL DEFAULT 0,
    total_stone_value_paise BIGINT NOT NULL DEFAULT 0,
    discount_paise BIGINT NOT NULL DEFAULT 0,
    taxable_amount_paise BIGINT NOT NULL DEFAULT 0,
    cgst_rate_percent NUMERIC(5,2) NOT NULL DEFAULT 1.50,
    cgst_paise BIGINT NOT NULL DEFAULT 0,
    sgst_rate_percent NUMERIC(5,2) NOT NULL DEFAULT 1.50,
    sgst_paise BIGINT NOT NULL DEFAULT 0,
    igst_rate_percent NUMERIC(5,2) NOT NULL DEFAULT 0.00,
    igst_paise BIGINT NOT NULL DEFAULT 0,
    total_gst_paise BIGINT NOT NULL DEFAULT 0,
    round_off_paise BIGINT NOT NULL DEFAULT 0,
    net_invoice_amount_paise BIGINT NOT NULL DEFAULT 0,
    old_gold_exchange_value_paise BIGINT NOT NULL DEFAULT 0,
    scheme_voucher_redemption_paise BIGINT NOT NULL DEFAULT 0,
    scheme_voucher_code VARCHAR(50),
    loyalty_discount_paise BIGINT NOT NULL DEFAULT 0,
    final_cash_card_upi_paid_paise BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL DEFAULT 'GENERATED', -- GENERATED, CANCELLED, AMENDED
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_invoices_tenant_number UNIQUE (tenant_id, invoice_number)
);

CREATE INDEX IF NOT EXISTS idx_invoices_tenant_date ON invoices(tenant_id, invoice_date);
CREATE INDEX IF NOT EXISTS idx_invoices_tenant_customer ON invoices(tenant_id, customer_id);

-- 6. Invoice Line Items
CREATE TABLE IF NOT EXISTS invoice_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    stock_item_id UUID REFERENCES stock_items(id) ON DELETE SET NULL,
    item_description VARCHAR(200) NOT NULL,
    hsn_code VARCHAR(20) NOT NULL DEFAULT '7113', -- 7113: Jewellery of precious metal
    tag_no VARCHAR(50),
    huid VARCHAR(20),
    metal VARCHAR(20) NOT NULL,
    purity VARCHAR(30) NOT NULL,
    gross_weight_grams NUMERIC(12,3) NOT NULL,
    net_weight_grams NUMERIC(12,3) NOT NULL,
    rate_paise_per_gram BIGINT NOT NULL,
    metal_value_paise BIGINT NOT NULL,
    making_charge_paise BIGINT NOT NULL DEFAULT 0,
    stone_price_paise BIGINT NOT NULL DEFAULT 0,
    taxable_value_paise BIGINT NOT NULL,
    gst_rate_percent NUMERIC(5,2) NOT NULL DEFAULT 3.00,
    gst_paise BIGINT NOT NULL,
    total_item_paise BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_invoice_items_invoice ON invoice_items(invoice_id);

-- 7. Old Gold Exchange Line Items
CREATE TABLE IF NOT EXISTS invoice_old_gold_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    item_description VARCHAR(150) NOT NULL,
    gross_weight_grams NUMERIC(12,3) NOT NULL,
    purity_assessed VARCHAR(30) NOT NULL DEFAULT '22K',
    melting_loss_percent NUMERIC(5,2) NOT NULL DEFAULT 2.00,
    net_pure_weight_grams NUMERIC(12,3) NOT NULL,
    buy_rate_paise_per_gram BIGINT NOT NULL,
    exchange_value_paise BIGINT NOT NULL,
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- 8. Invoice Split Payment Transactions
CREATE TABLE IF NOT EXISTS invoice_payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    payment_mode VARCHAR(30) NOT NULL, -- CASH, UPI, CARD, SCHEME_VOUCHER, OLD_GOLD, LOYALTY_POINTS
    amount_paise BIGINT NOT NULL,
    transaction_reference VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- 9. Credit Notes (Returns & Cancellations)
CREATE TABLE IF NOT EXISTS credit_notes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    branch_id UUID REFERENCES branches(id) ON DELETE SET NULL,
    credit_note_number VARCHAR(60) NOT NULL,
    original_invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE RESTRICT,
    issue_date DATE NOT NULL,
    reason VARCHAR(50) NOT NULL, -- CUSTOMER_RETURN, DEFECT_EXCHANGE, BILLING_CORRECTION
    refund_amount_paise BIGINT NOT NULL,
    refund_mode VARCHAR(30) NOT NULL, -- STORE_CREDIT_VOUCHER, CASH, UPI, BANK_TRANSFER
    notes TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    created_by UUID,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_credit_notes_tenant_num UNIQUE (tenant_id, credit_note_number)
);

-- 10. Enable Row-Level Security
ALTER TABLE stock_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE stock_movements ENABLE ROW LEVEL SECURITY;
ALTER TABLE gift_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE gift_issues ENABLE ROW LEVEL SECURITY;
ALTER TABLE invoice_sequences ENABLE ROW LEVEL SECURITY;
ALTER TABLE invoices ENABLE ROW LEVEL SECURITY;
ALTER TABLE invoice_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE invoice_old_gold_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE invoice_payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE credit_notes ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_stock_items ON stock_items;
CREATE POLICY tenant_isolation_stock_items ON stock_items
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_stock_movements ON stock_movements;
CREATE POLICY tenant_isolation_stock_movements ON stock_movements
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_gift_items ON gift_items;
CREATE POLICY tenant_isolation_gift_items ON gift_items
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_gift_issues ON gift_issues;
CREATE POLICY tenant_isolation_gift_issues ON gift_issues
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_invoice_sequences ON invoice_sequences;
CREATE POLICY tenant_isolation_invoice_sequences ON invoice_sequences
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_invoices ON invoices;
CREATE POLICY tenant_isolation_invoices ON invoices
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_invoice_items ON invoice_items;
CREATE POLICY tenant_isolation_invoice_items ON invoice_items
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_invoice_old_gold ON invoice_old_gold_items;
CREATE POLICY tenant_isolation_invoice_old_gold ON invoice_old_gold_items
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_invoice_payments ON invoice_payments;
CREATE POLICY tenant_isolation_invoice_payments ON invoice_payments
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_credit_notes ON credit_notes;
CREATE POLICY tenant_isolation_credit_notes ON credit_notes
    FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- 11. Seed Inventory & Gift Items for Demo Jewellers
DO $$
DECLARE
    v_demo_id UUID;
    v_branch_id UUID;
    v_prod_id UUID;
    v_stock_id UUID;
BEGIN
    SELECT id INTO v_demo_id FROM tenants WHERE code = 'demo-jewellers' LIMIT 1;
    IF v_demo_id IS NOT NULL THEN
        SELECT id INTO v_branch_id FROM branches WHERE tenant_id = v_demo_id LIMIT 1;
        SELECT id INTO v_prod_id FROM products WHERE tenant_id = v_demo_id LIMIT 1;

        -- Seed Gift Items
        INSERT INTO gift_items (tenant_id, gift_code, name, cost_paise, stock_quantity, reorder_level, description)
        VALUES
        (v_demo_id, 'GIFT-SILV-COIN-10G', '10g Pure 999 Silver Coin in Velveteen Box', 95000, 50, 10, 'Complimentary gift for 11-month matured chit customers'),
        (v_demo_id, 'GIFT-PUJA-BELL', 'Handcrafted Brass Puja Bell', 45000, 30, 5, 'Special festive gift for Diwali and Akshaya Tritiya'),
        (v_demo_id, 'GIFT-SILV-DIYA', 'Pure Silver Diya / Kamakshi Lamp', 250000, 20, 5, 'VIP customer referral appreciation gift')
        ON CONFLICT (tenant_id, gift_code) DO NOTHING;

        -- Seed Stock Items with HUID
        IF v_branch_id IS NOT NULL AND v_prod_id IS NOT NULL THEN
            INSERT INTO stock_items (tenant_id, branch_id, product_id, tag_no, huid, metal, purity, gross_weight_grams, net_weight_grams, making_charge_type, making_charge_value, cost_price_paise, location_counter, status)
            VALUES
            (v_demo_id, v_branch_id, v_prod_id, 'TAG-NECK-1001', 'HUID91', 'GOLD', '22K', 28.500, 28.500, 'PERCENTAGE', 12.00, 18500000, 'COUNTER_1', 'IN_STOCK'),
            (v_demo_id, v_branch_id, v_prod_id, 'TAG-NECK-1002', 'HUID92', 'GOLD', '22K', 28.500, 28.500, 'PERCENTAGE', 12.00, 18500000, 'COUNTER_1', 'IN_STOCK'),
            (v_demo_id, v_branch_id, v_prod_id, 'TAG-BANG-2001', 'HUID88', 'GOLD', '22K', 32.000, 32.000, 'PERCENTAGE', 10.50, 21000000, 'COUNTER_2', 'IN_STOCK')
            ON CONFLICT (tenant_id, tag_no) DO NOTHING;

            SELECT id INTO v_stock_id FROM stock_items WHERE tenant_id = v_demo_id AND tag_no = 'TAG-NECK-1001' LIMIT 1;
            IF v_stock_id IS NOT NULL THEN
                INSERT INTO stock_movements (tenant_id, stock_item_id, branch_id, movement_type, net_weight_grams, quantity, reference_type, remarks)
                VALUES
                (v_demo_id, v_stock_id, v_branch_id, 'PURCHASE_INWARD', 28.500, 1, 'INITIAL_INWARD', 'Initial tagged showroom inventory receipt');
            END IF;
        END IF;
    END IF;
END $$;

-- ============================================================================
-- Phase 9: E-commerce Store, Catalog, Dynamic Bullion Pricing, Try-On & Orders
-- ============================================================================

-- 1. Product Categories Hierarchy
CREATE TABLE IF NOT EXISTS categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    parent_id UUID REFERENCES categories(id) ON DELETE SET NULL,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(120) NOT NULL,
    description TEXT,
    image_url VARCHAR(500),
    display_order INT DEFAULT 1,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_categories_tenant_slug UNIQUE (tenant_id, slug)
);

CREATE INDEX IF NOT EXISTS idx_categories_tenant ON categories(tenant_id, is_active, display_order);

-- 2. Products Master Table
CREATE TABLE IF NOT EXISTS products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    category_id UUID REFERENCES categories(id) ON DELETE SET NULL,
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(250) NOT NULL,
    sku VARCHAR(100) NOT NULL,
    description TEXT,
    metal VARCHAR(20) NOT NULL, -- GOLD, SILVER, PLATINUM
    purity VARCHAR(20) NOT NULL, -- 24K, 22K, 18K, 999, 925
    gross_weight_grams NUMERIC(12,3) NOT NULL,
    net_weight_grams NUMERIC(12,3) NOT NULL,
    stone_weight_grams NUMERIC(12,3) DEFAULT 0.000,
    stone_price_paise BIGINT NOT NULL DEFAULT 0,
    making_charge_type VARCHAR(20) NOT NULL DEFAULT 'PERCENTAGE', -- PERCENTAGE, FLAT, PER_GRAM
    making_charge_value NUMERIC(10,2) NOT NULL DEFAULT 12.00,
    huid_hallmark_no VARCHAR(50),
    stock_quantity INT NOT NULL DEFAULT 1,
    is_featured BOOLEAN DEFAULT FALSE,
    is_active BOOLEAN DEFAULT TRUE,
    tags TEXT[],
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_products_tenant_sku UNIQUE (tenant_id, sku),
    CONSTRAINT uk_products_tenant_slug UNIQUE (tenant_id, slug)
);

CREATE INDEX IF NOT EXISTS idx_products_tenant_category ON products(tenant_id, category_id, is_active);
CREATE INDEX IF NOT EXISTS idx_products_metal_purity ON products(tenant_id, metal, purity);

-- 3. Product Media Gallery
CREATE TABLE IF NOT EXISTS product_media (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    media_url VARCHAR(500) NOT NULL,
    media_type VARCHAR(20) NOT NULL DEFAULT 'IMAGE', -- IMAGE, VIDEO
    is_primary BOOLEAN DEFAULT FALSE,
    display_order INT DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_product_media_product ON product_media(tenant_id, product_id, display_order);

-- 4. Product AR Try-On Metadata & Landmark Anchors
CREATE TABLE IF NOT EXISTS product_tryon_assets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    anchor_type VARCHAR(30) NOT NULL, -- EARRING, NECKLACE, RING, BANGLE, NOSE_PIN, MAANG_TIKKA
    asset_url VARCHAR(500) NOT NULL,
    scale_factor NUMERIC(6,3) DEFAULT 1.000,
    offset_x NUMERIC(6,3) DEFAULT 0.000,
    offset_y NUMERIC(6,3) DEFAULT 0.000,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_product_tryon_product ON product_tryon_assets(tenant_id, product_id);

-- 5. Pincode Serviceability & Delivery Configuration
CREATE TABLE IF NOT EXISTS pincode_serviceability (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    pincode VARCHAR(10) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    is_serviceable BOOLEAN DEFAULT TRUE,
    cod_allowed BOOLEAN DEFAULT TRUE,
    estimated_delivery_days INT DEFAULT 3,
    shipping_charge_paise BIGINT DEFAULT 0,
    CONSTRAINT uk_pincode_tenant UNIQUE (tenant_id, pincode)
);

CREATE INDEX IF NOT EXISTS idx_pincode_lookup ON pincode_serviceability(tenant_id, pincode);

-- 6. Customer Orders Master Table
CREATE TABLE IF NOT EXISTS orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    order_number VARCHAR(50) NOT NULL,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'PLACED', -- PLACED, CONFIRMED, PACKED, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED, RETURNED
    payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, PAID, REFUNDED, FAILED
    payment_id UUID REFERENCES payment_transactions(id) ON DELETE SET NULL,
    scheme_voucher_id UUID, -- For "Pay with savings scheme" matured voucher checkout
    metal_amount_paise BIGINT NOT NULL,
    making_charge_paise BIGINT NOT NULL,
    stone_amount_paise BIGINT NOT NULL DEFAULT 0,
    subtotal_paise BIGINT NOT NULL,
    gst_paise BIGINT NOT NULL, -- 3% GST on precious metals & jewellery
    shipping_paise BIGINT NOT NULL DEFAULT 0,
    discount_paise BIGINT NOT NULL DEFAULT 0,
    total_payable_paise BIGINT NOT NULL,
    shipping_name VARCHAR(150) NOT NULL,
    shipping_phone VARCHAR(20) NOT NULL,
    shipping_address TEXT NOT NULL,
    shipping_pincode VARCHAR(20) NOT NULL,
    awb_number VARCHAR(100),
    courier_partner VARCHAR(50),
    cancellation_reason VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_orders_tenant_number UNIQUE (tenant_id, order_number)
);

CREATE INDEX IF NOT EXISTS idx_orders_tenant_customer ON orders(tenant_id, customer_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_orders_tenant_status ON orders(tenant_id, status);

-- 7. Order Items (Preserving live price calculation snapshot)
CREATE TABLE IF NOT EXISTS order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity INT NOT NULL DEFAULT 1,
    unit_price_paise BIGINT NOT NULL,
    metal_rate_paise_per_gram BIGINT NOT NULL,
    net_weight_grams NUMERIC(12,3) NOT NULL,
    making_charge_paise BIGINT NOT NULL,
    stone_price_paise BIGINT NOT NULL DEFAULT 0,
    gst_paise BIGINT NOT NULL,
    total_item_paise BIGINT NOT NULL,
    product_snapshot_json JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_order_items_order ON order_items(tenant_id, order_id);

-- 8. Order Status Tracking Timeline
CREATE TABLE IF NOT EXISTS order_timeline (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    actor_type VARCHAR(20), -- CUSTOMER, STAFF, LOGISTICS, SYSTEM
    actor_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_order_timeline_order ON order_timeline(tenant_id, order_id, created_at ASC);

-- 9. Row-Level Security (RLS) on all Phase 9 tables (Rule 1)
ALTER TABLE categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE products ENABLE ROW LEVEL SECURITY;
ALTER TABLE product_media ENABLE ROW LEVEL SECURITY;
ALTER TABLE product_tryon_assets ENABLE ROW LEVEL SECURITY;
ALTER TABLE pincode_serviceability ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE order_timeline ENABLE ROW LEVEL SECURITY;

DO $$ BEGIN
    DROP POLICY IF EXISTS categories_tenant_isolation ON categories;
    CREATE POLICY categories_tenant_isolation ON categories
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS products_tenant_isolation ON products;
    CREATE POLICY products_tenant_isolation ON products
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS product_media_tenant_isolation ON product_media;
    CREATE POLICY product_media_tenant_isolation ON product_media
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS product_tryon_tenant_isolation ON product_tryon_assets;
    CREATE POLICY product_tryon_tenant_isolation ON product_tryon_assets
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS pincode_serv_tenant_isolation ON pincode_serviceability;
    CREATE POLICY pincode_serv_tenant_isolation ON pincode_serviceability
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS orders_tenant_isolation ON orders;
    CREATE POLICY orders_tenant_isolation ON orders
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS order_items_tenant_isolation ON order_items;
    CREATE POLICY order_items_tenant_isolation ON order_items
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS order_timeline_tenant_isolation ON order_timeline;
    CREATE POLICY order_timeline_tenant_isolation ON order_timeline
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
END $$;

-- 10. Pre-seed Default Categories, Pincodes & Products for Demo Jewellers
DO $$
DECLARE
    v_demo_tenant_id UUID;
    v_cat_necklaces UUID;
    v_cat_rings UUID;
    v_cat_earrings UUID;
    v_cat_bangles UUID;
    v_cat_coins UUID;
    v_prod_necklace UUID;
    v_prod_ring UUID;
    v_prod_earring UUID;
BEGIN
    SELECT id INTO v_demo_tenant_id FROM tenants WHERE code = 'demo-jewellers' LIMIT 1;
    IF v_demo_tenant_id IS NOT NULL THEN
        -- Seed Categories
        INSERT INTO categories (id, tenant_id, name, slug, description, display_order)
        VALUES 
        ('b0000000-0000-0000-0000-000000000001', v_demo_tenant_id, 'Gold Necklaces', 'gold-necklaces', 'Traditional handcrafted 22K gold bridal and casual necklaces', 1),
        ('b0000000-0000-0000-0000-000000000002', v_demo_tenant_id, 'Finger Rings', 'finger-rings', '22K & 18K designer gold and solitaire diamond rings', 2),
        ('b0000000-0000-0000-0000-000000000003', v_demo_tenant_id, 'Earrings & Jhumkas', 'earrings-jhumkas', 'Exquisite jhumkas, drops, and studs for all occasions', 3),
        ('b0000000-0000-0000-0000-000000000004', v_demo_tenant_id, 'Bangles & Kadas', 'bangles-kadas', 'Heavy wedding bangles and lightweight daily wear kadas', 4),
        ('b0000000-0000-0000-0000-000000000005', v_demo_tenant_id, 'Bullion Coins & Bars', 'coins-and-bars', 'Hallmarked 24K 999 fine gold coins and 999 silver coins', 5)
        ON CONFLICT (tenant_id, slug) DO NOTHING;

        -- Seed Pincodes
        INSERT INTO pincode_serviceability (tenant_id, pincode, city, state, is_serviceable, cod_allowed, estimated_delivery_days, shipping_charge_paise)
        VALUES
        (v_demo_tenant_id, '600001', 'Chennai', 'Tamil Nadu', true, true, 2, 0),
        (v_demo_tenant_id, '600017', 'Chennai', 'Tamil Nadu', true, true, 2, 0),
        (v_demo_tenant_id, '560001', 'Bengaluru', 'Karnataka', true, true, 3, 0),
        (v_demo_tenant_id, '400001', 'Mumbai', 'Maharashtra', true, true, 3, 0),
        (v_demo_tenant_id, '110001', 'New Delhi', 'Delhi', true, false, 4, 15000)
        ON CONFLICT (tenant_id, pincode) DO NOTHING;

        -- Seed Products
        INSERT INTO products (id, tenant_id, category_id, name, slug, sku, description, metal, purity, gross_weight_grams, net_weight_grams, stone_weight_grams, stone_price_paise, making_charge_type, making_charge_value, huid_hallmark_no, stock_quantity, is_featured, tags)
        VALUES
        ('c0000000-0000-0000-0000-000000000001', v_demo_tenant_id, 'b0000000-0000-0000-0000-000000000001', 'Kalyani Royal Antique 22K Gold Haram', 'kalyani-royal-antique-gold-haram', 'SKU-NECK-001', 'Intricately handcrafted antique temple jewellery haram featuring Goddess Lakshmi motif.', 'GOLD', '22K', 32.500, 31.000, 1.500, 1200000, 'PERCENTAGE', 14.00, 'HUID-TN-98124', 5, true, ARRAY['bridal', 'antique', 'temple', 'wedding']),
        ('c0000000-0000-0000-0000-000000000002', v_demo_tenant_id, 'b0000000-0000-0000-0000-000000000002', 'Navratna Floral Solitaire Gold Ring', 'navratna-floral-solitaire-gold-ring', 'SKU-RING-002', 'Modern 22K gold floral band studded with auspicious Navratna certified gemstones.', 'GOLD', '22K', 6.200, 5.800, 0.400, 450000, 'FLAT', 85000, 'HUID-TN-45129', 12, true, ARRAY['daily wear', 'navratna', 'gemstone']),
        ('c0000000-0000-0000-0000-000000000003', v_demo_tenant_id, 'b0000000-0000-0000-0000-000000000003', 'Mayuri Peacock Filigree 22K Jhumkas', 'mayuri-peacock-filigree-jhumkas', 'SKU-EARR-003', 'Traditional peacock motif gold jhumkas with delicate hanging pearl drops.', 'GOLD', '22K', 14.800, 14.200, 0.600, 200000, 'PER_GRAM', 42000, 'HUID-TN-77182', 8, true, ARRAY['jhumka', 'traditional', 'peacock'])
        ON CONFLICT (tenant_id, sku) DO NOTHING;

        -- Seed Media
        INSERT INTO product_media (tenant_id, product_id, media_url, is_primary, display_order)
        VALUES
        (v_demo_tenant_id, 'c0000000-0000-0000-0000-000000000001', 'https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=800&q=80', true, 1),
        (v_demo_tenant_id, 'c0000000-0000-0000-0000-000000000002', 'https://images.unsplash.com/photo-1605100804763-247f67b3557e?auto=format&fit=crop&w=800&q=80', true, 1),
        (v_demo_tenant_id, 'c0000000-0000-0000-0000-000000000003', 'https://images.unsplash.com/photo-1630019852942-f89202989a59?auto=format&fit=crop&w=800&q=80', true, 1)
        ON CONFLICT DO NOTHING;

        -- Seed Try-On Assets
        INSERT INTO product_tryon_assets (tenant_id, product_id, anchor_type, asset_url, scale_factor, offset_x, offset_y)
        VALUES
        (v_demo_tenant_id, 'c0000000-0000-0000-0000-000000000001', 'NECKLACE', 'https://assets.aurum.jewels/tryon/necklace-haram-001.png', 1.050, 0.000, 0.120),
        (v_demo_tenant_id, 'c0000000-0000-0000-0000-000000000002', 'RING', 'https://assets.aurum.jewels/tryon/ring-solitaire-002.png', 1.000, 0.000, 0.000),
        (v_demo_tenant_id, 'c0000000-0000-0000-0000-000000000003', 'EARRING', 'https://assets.aurum.jewels/tryon/earring-jhumka-003.png', 1.000, 0.050, -0.020)
        ON CONFLICT DO NOTHING;
    END IF;
END $$;

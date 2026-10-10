-- ============================================================================
-- Phase 7: Omnichannel Notifications Engine, Campaigns & Reminders
-- ============================================================================

-- 1. Notification Templates
CREATE TABLE IF NOT EXISTS notification_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    template_code VARCHAR(50) NOT NULL,
    channel VARCHAR(20) NOT NULL, -- SMS, WHATSAPP, PUSH, EMAIL, IN_APP
    language VARCHAR(10) NOT NULL DEFAULT 'en', -- en, ta, hi
    title VARCHAR(255),
    body_template TEXT NOT NULL,
    meta_variables JSONB,
    active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_template_tenant_code_chan_lang UNIQUE (tenant_id, template_code, channel, language)
);

CREATE INDEX IF NOT EXISTS idx_notification_templates_lookup 
ON notification_templates(tenant_id, template_code, channel, language);

-- 2. Customer Notification Preferences
CREATE TABLE IF NOT EXISTS customer_notification_preferences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    allow_sms BOOLEAN NOT NULL DEFAULT true,
    allow_whatsapp BOOLEAN NOT NULL DEFAULT true,
    allow_push BOOLEAN NOT NULL DEFAULT true,
    allow_email BOOLEAN NOT NULL DEFAULT true,
    preferred_language VARCHAR(10) NOT NULL DEFAULT 'en',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_cust_notif_prefs UNIQUE (tenant_id, customer_id)
);

CREATE INDEX IF NOT EXISTS idx_cust_notif_prefs ON customer_notification_preferences(tenant_id, customer_id);

-- 3. Broadcast Campaigns
CREATE TABLE IF NOT EXISTS notification_campaigns (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    channel VARCHAR(20) NOT NULL, -- SMS, WHATSAPP, PUSH, EMAIL
    target_audience VARCHAR(50) NOT NULL, -- ALL_CUSTOMERS, ACTIVE_SCHEME_HOLDERS, OVERDUE_CUSTOMERS, HIGH_NET_WORTH
    message_body TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT', -- DRAFT, SCHEDULED, PROCESSING, COMPLETED, CANCELLED
    scheduled_at TIMESTAMPTZ,
    sent_at TIMESTAMPTZ,
    total_recipients INT NOT NULL DEFAULT 0,
    delivered_count INT NOT NULL DEFAULT 0,
    failed_count INT NOT NULL DEFAULT 0,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_notif_campaigns_tenant_status 
ON notification_campaigns(tenant_id, status, created_at DESC);

-- 4. Notification Delivery Audit Log
CREATE TABLE IF NOT EXISTS notification_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    campaign_id UUID REFERENCES notification_campaigns(id) ON DELETE SET NULL,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    recipient_destination VARCHAR(255) NOT NULL,
    channel VARCHAR(20) NOT NULL, -- SMS, WHATSAPP, PUSH, EMAIL, IN_APP
    template_code VARCHAR(50),
    title VARCHAR(255),
    message_body TEXT NOT NULL,
    delivery_status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, SENT, DELIVERED, FAILED
    external_message_id VARCHAR(100),
    error_reason VARCHAR(255),
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_notif_logs_tenant_dest 
ON notification_logs(tenant_id, recipient_destination, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notif_logs_cust_inapp 
ON notification_logs(tenant_id, customer_id, channel, read_at);

-- 5. Enable Row-Level Security (RLS)
ALTER TABLE notification_templates ENABLE ROW LEVEL SECURITY;
ALTER TABLE customer_notification_preferences ENABLE ROW LEVEL SECURITY;
ALTER TABLE notification_campaigns ENABLE ROW LEVEL SECURITY;
ALTER TABLE notification_logs ENABLE ROW LEVEL SECURITY;

DO $$ BEGIN
    DROP POLICY IF EXISTS notification_templates_tenant_isolation ON notification_templates;
    CREATE POLICY notification_templates_tenant_isolation ON notification_templates
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS customer_notif_prefs_tenant_isolation ON customer_notification_preferences;
    CREATE POLICY customer_notif_prefs_tenant_isolation ON customer_notification_preferences
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS notification_campaigns_tenant_isolation ON notification_campaigns;
    CREATE POLICY notification_campaigns_tenant_isolation ON notification_campaigns
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

    DROP POLICY IF EXISTS notification_logs_tenant_isolation ON notification_logs;
    CREATE POLICY notification_logs_tenant_isolation ON notification_logs
        FOR ALL USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
END $$;

-- 6. Pre-seed Default Templates for Demo Jewellers (English, Tamil, Hindi)
DO $$
DECLARE
    v_demo_tenant_id UUID;
BEGIN
    SELECT id INTO v_demo_tenant_id FROM tenants WHERE code = 'demo-jewellers' LIMIT 1;
    IF v_demo_tenant_id IS NOT NULL THEN
        -- English Templates
        INSERT INTO notification_templates (tenant_id, template_code, channel, language, title, body_template, meta_variables)
        VALUES 
        (v_demo_tenant_id, 'PAYMENT_REMINDER_DUE', 'WHATSAPP', 'en', 'Chit Due Reminder',
         'Dear {{customerName}}, your monthly gold chit instalment of {{amount}} for {{schemeName}} is due on {{dueDate}}. Pay conveniently via link: {{payLink}} - {{jewellerName}}',
         '["customerName", "amount", "schemeName", "dueDate", "payLink", "jewellerName"]'::jsonb),
        (v_demo_tenant_id, 'PAYMENT_RECEIPT', 'SMS', 'en', 'Payment Confirmed',
         'Recd {{amount}} for chit {{accountNumber}}, Rcpt: {{receiptNumber}}. Metal credited: {{weightGrams}}g. - {{jewellerName}}',
         '["amount", "accountNumber", "receiptNumber", "weightGrams", "jewellerName"]'::jsonb),
        (v_demo_tenant_id, 'RATE_ALERT_DROP', 'PUSH', 'en', 'Gold Price Alert! 🔔',
         '22K Gold rate has dropped to {{ratePerGram}}/g! Great time to accumulate metal in your vault.',
         '["ratePerGram"]'::jsonb),
        (v_demo_tenant_id, 'SCHEME_MATURED', 'WHATSAPP', 'en', 'Congratulations! Chit Matured',
         'Dear {{customerName}}, your chit {{accountNumber}} has matured! Your maturity voucher {{voucherCode}} is ready for redemption at {{jewellerName}} showroom.',
         '["customerName", "accountNumber", "voucherCode", "jewellerName"]'::jsonb),

        -- Tamil Templates (தமிழ்)
        (v_demo_tenant_id, 'PAYMENT_REMINDER_DUE', 'WHATSAPP', 'ta', 'தவணை நினைவூட்டல்',
         'அன்பார்ந்த {{customerName}}, தங்க சேமிப்பு திட்டத்தின் தவணை தொகை {{amount}} செலுத்த கடைசி நாள் {{dueDate}}. ஆன்லைனில் செலுத்த: {{payLink}} - {{jewellerName}}',
         '["customerName", "amount", "schemeName", "dueDate", "payLink", "jewellerName"]'::jsonb),
        (v_demo_tenant_id, 'PAYMENT_RECEIPT', 'SMS', 'ta', 'ரசீது உறுதிப்படுத்தல்',
         'தவணை தொகை {{amount}} பெறப்பட்டது. ரசீது எண்: {{receiptNumber}}. வரவு வைக்கப்பட்ட தங்கம்: {{weightGrams}}g. - {{jewellerName}}',
         '["amount", "receiptNumber", "weightGrams", "jewellerName"]'::jsonb),

        -- Hindi Templates (हिन्दी)
        (v_demo_tenant_id, 'PAYMENT_REMINDER_DUE', 'WHATSAPP', 'hi', 'किस्त भुगतान अनुस्मारक',
         'प्रिय {{customerName}}, आपकी गोल्ड बचत योजना की मासिक किस्त {{amount}} का भुगतान {{dueDate}} तक देय है। ऑनलाइन भुगतान लिंक: {{payLink}} - {{jewellerName}}',
         '["customerName", "amount", "schemeName", "dueDate", "payLink", "jewellerName"]'::jsonb),
        (v_demo_tenant_id, 'PAYMENT_RECEIPT', 'SMS', 'hi', 'भुगतान रसीद',
         'आपकी किस्त राशि {{amount}} प्राप्त हुई। रसीद सं.: {{receiptNumber}}। कुल जमा सोना: {{weightGrams}}g। - {{jewellerName}}',
         '["amount", "receiptNumber", "weightGrams", "jewellerName"]'::jsonb)
        ON CONFLICT (tenant_id, template_code, channel, language) DO NOTHING;
    END IF;
END $$;

-- Phase 12: Support Ticketing, In-App Help Centre, Tenant Health & DPDP Privacy Engine

CREATE TABLE IF NOT EXISTS support_tickets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    ticket_number VARCHAR(50) NOT NULL,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    customer_name VARCHAR(150),
    customer_phone VARCHAR(20),
    category VARCHAR(50) NOT NULL DEFAULT 'GENERAL', -- PAYMENTS, SCHEME_PASSBOOK, KYC, DELIVERY, GENERAL
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM', -- LOW, MEDIUM, HIGH, URGENT
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN', -- OPEN, IN_PROGRESS, WAITING_ON_CUSTOMER, RESOLVED, CLOSED
    subject VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    assigned_staff_id UUID REFERENCES staff_profiles(id) ON DELETE SET NULL,
    assigned_staff_name VARCHAR(150),
    sla_due_at TIMESTAMPTZ,
    satisfaction_rating INT, -- 1 to 5
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ticket_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    ticket_id UUID NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
    sender_type VARCHAR(20) NOT NULL, -- CUSTOMER, STAFF, SYSTEM
    sender_id UUID NOT NULL,
    sender_name VARCHAR(150),
    message TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS support_faqs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    category VARCHAR(50) NOT NULL DEFAULT 'GENERAL',
    question VARCHAR(255) NOT NULL,
    answer TEXT NOT NULL,
    display_order INT DEFAULT 0,
    active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS privacy_data_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    request_type VARCHAR(30) NOT NULL, -- EXPORT_DATA, DELETE_ACCOUNT
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, PROCESSING, COMPLETED, REJECTED
    reason TEXT,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ
);

-- Enable Row-Level Security (Rule 1)
ALTER TABLE support_tickets ENABLE ROW LEVEL SECURITY;
ALTER TABLE ticket_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE support_faqs ENABLE ROW LEVEL SECURITY;
ALTER TABLE privacy_data_requests ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_support_tickets ON support_tickets
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

CREATE POLICY tenant_isolation_ticket_messages ON ticket_messages
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

CREATE POLICY tenant_isolation_support_faqs ON support_faqs
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

CREATE POLICY tenant_isolation_privacy_data_requests ON privacy_data_requests
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_support_tickets_tenant_status ON support_tickets(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_support_tickets_customer ON support_tickets(tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_ticket_messages_ticket ON ticket_messages(ticket_id);
CREATE INDEX IF NOT EXISTS idx_support_faqs_tenant ON support_faqs(tenant_id, active, display_order);

-- Seed initial FAQ knowledge base for Demo Jewellers
DO $$
DECLARE
    v_tenant_id UUID := '00000000-0000-0000-0000-000000000001';
BEGIN
    INSERT INTO support_faqs (tenant_id, category, question, answer, display_order, active)
    VALUES
        (v_tenant_id, 'SCHEMES', 'How does the gold savings scheme maturity bonus work?', 'When you complete all 11 monthly instalments on time, our showroom contributes the 12th instalment as a loyalty bonus. You can redeem 100% of the accumulated gold weight without making charges on selected jewellery.', 1, true),
        (v_tenant_id, 'PAYMENTS', 'Can I pay my instalment using UPI or Net Banking?', 'Yes, AURUM supports instant UPI QR codes, Google Pay, PhonePe, and all major debit/credit cards with 0% transaction charges.', 2, true),
        (v_tenant_id, 'SECURITY', 'Is Digi Gold 100% backed by physical bullion?', 'Every gram of Digi Gold purchased is allocated in audited, insured Brink''s / Sequel bullion vaults. You can redeem it for physical coins or jewellery anytime.', 3, true),
        (v_tenant_id, 'DOORSTEP', 'How do I request doorstep cash collection by an authorized agent?', 'You can book an agent collection visit in your mobile app under Field Collections, or call our branch helpline. The agent will scan your passbook and issue an instant Bluetooth printed receipt.', 4, true)
    ON CONFLICT DO NOTHING;
END $$;

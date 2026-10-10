-- Phase 11: Reports, Analytics & AI Insights Engine
-- Scheduled reports, saved AI recommendations, and executive analytics metadata

CREATE TABLE IF NOT EXISTS report_schedules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    report_code VARCHAR(100) NOT NULL,
    report_name VARCHAR(255) NOT NULL,
    frequency VARCHAR(50) NOT NULL DEFAULT 'WEEKLY', -- DAILY, WEEKLY, MONTHLY
    recipient_emails VARCHAR(500) NOT NULL,
    format VARCHAR(20) NOT NULL DEFAULT 'PDF', -- PDF, CSV
    filter_params JSONB,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_run_at TIMESTAMPTZ,
    next_run_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS saved_insights (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    category VARCHAR(50) NOT NULL, -- SCHEMES, SALES, INVENTORY, RISK, MARKETING
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    evidence_metrics JSONB,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM', -- HIGH, MEDIUM, LOW
    action_type VARCHAR(100) NOT NULL, -- BROADCAST_CAMPAIGN, STOCK_REORDER, COLLECTION_FOLLOWUP, PROMOTIONAL_OFFER
    action_payload JSONB,
    status VARCHAR(50) NOT NULL DEFAULT 'NEW', -- NEW, ACTED_UPON, DISMISSED
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Enable Row-Level Security (Rule 1)
ALTER TABLE report_schedules ENABLE ROW LEVEL SECURITY;
ALTER TABLE saved_insights ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_report_schedules ON report_schedules
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

CREATE POLICY tenant_isolation_saved_insights ON saved_insights
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- Indexes for fast query performance
CREATE INDEX IF NOT EXISTS idx_report_schedules_tenant ON report_schedules(tenant_id, active);
CREATE INDEX IF NOT EXISTS idx_saved_insights_tenant ON saved_insights(tenant_id, status, created_at DESC);

-- Seed initial report schedules for Demo Jewellers
DO $$
DECLARE
    v_tenant_id UUID := '00000000-0000-0000-0000-000000000001';
BEGIN
    INSERT INTO report_schedules (tenant_id, report_code, report_name, frequency, recipient_emails, format, active)
    VALUES
        (v_tenant_id, 'COLLECTION_SUMMARY', 'Daily Collection Summary', 'DAILY', 'owner@demojewellers.com', 'PDF', true),
        (v_tenant_id, 'SCHEME_LIABILITY', 'Weekly Scheme Liability Report', 'WEEKLY', 'finance@demojewellers.com', 'PDF', true),
        (v_tenant_id, 'GST_SUMMARY', 'Monthly GST Output Tax Report', 'MONTHLY', 'ca@demojewellers.com', 'CSV', true)
    ON CONFLICT DO NOTHING;
END $$;

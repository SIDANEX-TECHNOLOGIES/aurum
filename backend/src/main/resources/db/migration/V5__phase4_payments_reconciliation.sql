-- Phase 4: Payments, Receipts, and Reconciliation Engine
-- All tables multi-tenant with Row-Level Security (RLS)

-- 1. Payment Transactions Master
CREATE TABLE payment_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    order_id VARCHAR(64) NOT NULL,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    enrolment_id UUID REFERENCES scheme_enrolments(id) ON DELETE SET NULL,
    instalment_number INT,
    gateway VARCHAR(32) NOT NULL, -- MOCK, RAZORPAY, CASH, UPI_MANUAL
    gateway_order_id VARCHAR(128),
    gateway_payment_id VARCHAR(128),
    amount_paise BIGINT NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, SUCCESS, FAILED, REFUNDED, RECONCILED
    payment_method VARCHAR(32), -- UPI, CARD, NETBANKING, WALLET, CASH
    upi_vpa VARCHAR(128),
    upi_rrn VARCHAR(64),
    receipt_number VARCHAR(64) NOT NULL,
    idempotency_key VARCHAR(128),
    failure_reason TEXT,
    reconciled_at TIMESTAMPTZ,
    reconciled_by VARCHAR(32), -- WEBHOOK, POLLING_JOB, MANUAL_STAFF
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Unique order per tenant
CREATE UNIQUE INDEX idx_payment_transactions_tenant_order ON payment_transactions(tenant_id, order_id);
CREATE UNIQUE INDEX idx_payment_transactions_tenant_receipt ON payment_transactions(tenant_id, receipt_number);
CREATE UNIQUE INDEX idx_payment_transactions_tenant_idempotency ON payment_transactions(tenant_id, idempotency_key) WHERE idempotency_key IS NOT NULL;
CREATE INDEX idx_payment_transactions_tenant_status ON payment_transactions(tenant_id, status);
CREATE INDEX idx_payment_transactions_tenant_customer ON payment_transactions(tenant_id, customer_id);
CREATE INDEX idx_payment_transactions_tenant_enrolment ON payment_transactions(tenant_id, enrolment_id);
CREATE INDEX idx_payment_transactions_gateway_pay_id ON payment_transactions(gateway, gateway_payment_id);

-- 2. Payment Reconciliation Logs
CREATE TABLE payment_reconciliation_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    transaction_id UUID NOT NULL REFERENCES payment_transactions(id) ON DELETE CASCADE,
    action VARCHAR(64) NOT NULL, -- ORDER_CREATED, WEBHOOK_RECEIVED, STATUS_UPDATED, RECONCILED, MISMATCH_FLAGGED
    previous_status VARCHAR(32),
    new_status VARCHAR(32),
    actor_type VARCHAR(32) NOT NULL, -- SYSTEM, WEBHOOK, STAFF
    actor_id UUID,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payment_recon_logs_tenant_tx ON payment_reconciliation_logs(tenant_id, transaction_id);

-- 3. Row-Level Security (RLS)
ALTER TABLE payment_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE payment_reconciliation_logs ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_payment_transactions ON payment_transactions;
CREATE POLICY tenant_isolation_payment_transactions ON payment_transactions
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

DROP POLICY IF EXISTS tenant_isolation_payment_reconciliation_logs ON payment_reconciliation_logs;
CREATE POLICY tenant_isolation_payment_reconciliation_logs ON payment_reconciliation_logs
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::UUID);

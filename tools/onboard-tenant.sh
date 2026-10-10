#!/usr/bin/env bash
# ==============================================================================
# AURUM Multi-Tenant Provisioning & White-Label Onboarding CLI
# ==============================================================================
# Usage:
#   ./tools/onboard-tenant.sh <path-to-tenant-yaml>
# Example:
#   ./tools/onboard-tenant.sh tenants/sri-lakshmi-jewellers/tenant.yaml
# ==============================================================================

set -euo pipefail

CONFIG_FILE="${1:-}"

if [[ -z "$CONFIG_FILE" || ! -f "$CONFIG_FILE" ]]; then
  echo "Error: Tenant config file not found or not specified."
  echo "Usage: ./tools/onboard-tenant.sh <path-to-tenant.yaml>"
  exit 1
fi

echo "=========================================================="
echo "🌟 AURUM White-Label Tenant Provisioning Pipeline"
echo "=========================================================="
echo "Reading configuration: $CONFIG_FILE"

# Extract fields using simple awk/sed/grep or python (python3 is standard on macOS/Linux)
TENANT_ID=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['tenant']['id'])" 2>/dev/null || grep -E "^\s*id:" "$CONFIG_FILE" | head -1 | awk '{print $2}' | tr -d '"')
TENANT_CODE=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['tenant']['code'])" 2>/dev/null || grep -E "^\s*code:" "$CONFIG_FILE" | head -1 | awk '{print $2}' | tr -d '"')
TENANT_NAME=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['tenant']['name'])" 2>/dev/null || grep -E "^\s*name:" "$CONFIG_FILE" | head -1 | cut -d'"' -f2)
LEGAL_NAME=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['tenant'].get('legalName', ''))" 2>/dev/null || grep -E "^\s*legalName:" "$CONFIG_FILE" | head -1 | cut -d'"' -f2)
GSTIN=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['tenant'].get('gstin', ''))" 2>/dev/null || grep -E "^\s*gstin:" "$CONFIG_FILE" | head -1 | awk '{print $2}' | tr -d '"')
PAN=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['tenant'].get('pan', ''))" 2>/dev/null || grep -E "^\s*pan:" "$CONFIG_FILE" | head -1 | awk '{print $2}' | tr -d '"')
PLAN=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['tenant'].get('plan', 'ENTERPRISE'))" 2>/dev/null || echo "ENTERPRISE")

PRIMARY_COLOR=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['branding'].get('primaryColor', '#D97706'))" 2>/dev/null || echo "#D97706")
SECONDARY_COLOR=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['branding'].get('secondaryColor', '#78350F'))" 2>/dev/null || echo "#78350F")
ACCENT_COLOR=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['branding'].get('accentColor', '#F59E0B'))" 2>/dev/null || echo "#F59E0B")
DISPLAY_NAME=$(python3 -c "import yaml; cfg=yaml.safe_load(open('$CONFIG_FILE')); print(cfg['branding'].get('displayName', '$TENANT_NAME'))" 2>/dev/null || echo "$TENANT_NAME")

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5434}"
DB_NAME="${DB_NAME:-aurum}"
DB_USER="${DB_USER:-aurum_user}"
DB_PASSWORD="${DB_PASSWORD:-aurum_password}"

echo "Tenant Name  : $TENANT_NAME"
echo "Tenant Code  : $TENANT_CODE"
echo "Tenant ID    : $TENANT_ID"
echo "Plan Tier    : $PLAN"
echo "Brand Colors : Primary=$PRIMARY_COLOR, Secondary=$SECONDARY_COLOR, Accent=$ACCENT_COLOR"
echo "Target DB    : $DB_HOST:$DB_PORT/$DB_NAME"
echo "----------------------------------------------------------"

PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -v ON_ERROR_STOP=1 <<EOSQL
BEGIN;

-- 1. Insert or update tenant master record
INSERT INTO tenants (id, code, name, status, created_at, updated_at)
VALUES ('$TENANT_ID', '$TENANT_CODE', '$TENANT_NAME', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (code) DO UPDATE 
SET name = EXCLUDED.name, updated_at = CURRENT_TIMESTAMP;

-- 2. Insert or update tenant branding
INSERT INTO tenant_branding (
    id, tenant_id, display_name, primary_color, secondary_color, accent_color, 
    created_at, updated_at
)
VALUES (
    gen_random_uuid(), '$TENANT_ID', '$DISPLAY_NAME', '$PRIMARY_COLOR', '$SECONDARY_COLOR', '$ACCENT_COLOR',
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
)
ON CONFLICT (tenant_id) DO UPDATE
SET display_name = EXCLUDED.display_name,
    primary_color = EXCLUDED.primary_color,
    secondary_color = EXCLUDED.secondary_color,
    accent_color = EXCLUDED.accent_color,
    updated_at = CURRENT_TIMESTAMP;

-- 3. Provision default branch if none exists
INSERT INTO branches (id, tenant_id, code, name, phone, address, city, state, pincode, is_head_office, status, created_at, updated_at)
SELECT gen_random_uuid(), '$TENANT_ID', 'HO-01', '$TENANT_NAME Head Showroom', '+919000000000', 'Commercial Complex', 'Coimbatore', 'Tamil Nadu', '641001', true, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM branches WHERE tenant_id = '$TENANT_ID');

-- 4. Enable baseline enterprise feature toggles
INSERT INTO tenant_feature (id, tenant_id, feature_key, enabled, created_at, updated_at)
VALUES 
    (gen_random_uuid(), '$TENANT_ID', 'CHIT_SCHEMES', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'GOLD_RATE_LOCK', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'DIGI_GOLD', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'POS_BILLING', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'PHYSICAL_INVENTORY', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'FIELD_COLLECTIONS', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'LOYALTY_REWARDS', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'E_COMMERCE_CATALOG', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'OMNICHANNEL_NOTIFICATIONS', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), '$TENANT_ID', 'SUPPORT_TICKETING', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (tenant_id, feature_key) DO UPDATE SET enabled = EXCLUDED.enabled, updated_at = CURRENT_TIMESTAMP;

-- 5. Seed default gold/silver rates for today
INSERT INTO metal_rates (tenant_id, metal, purity, sell_rate_paise, buy_rate_paise, source, created_by)
VALUES 
    ('$TENANT_ID', 'GOLD', '24K', 725000, 715000, 'ONBOARDING', 'SYSTEM'),
    ('$TENANT_ID', 'GOLD', '22K', 665000, 655000, 'ONBOARDING', 'SYSTEM'),
    ('$TENANT_ID', 'SILVER', '999', 9200, 9000, 'ONBOARDING', 'SYSTEM')
ON CONFLICT DO NOTHING;

-- 6. Log audit entry for onboarding
INSERT INTO audit_log (id, tenant_id, actor_id, actor_type, action, entity_type, entity_id, created_at)
VALUES (gen_random_uuid(), '$TENANT_ID', '00000000-0000-0000-0000-000000000000', 'SUPER_ADMIN', 'ONBOARD_TENANT', 'TENANT', '$TENANT_ID', CURRENT_TIMESTAMP);

COMMIT;
EOSQL

echo "=========================================================="
echo "✅ Tenant Provisioned Successfully!"
echo "Tenant Code      : $TENANT_CODE"
echo "Tenant UUID      : $TENANT_ID"
echo "Branding Primary : $PRIMARY_COLOR"
echo "Portal Domain    : https://$TENANT_CODE.aurum.gold"
echo "Mobile Slug      : X-Tenant-Code: $TENANT_CODE"
echo "=========================================================="

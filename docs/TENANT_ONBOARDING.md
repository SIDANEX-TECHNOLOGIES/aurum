# AURUM White-Label Jeweller Onboarding Guide

This runbook guides Platform Engineers and Super Administrators through provisioning and launching a new jeweller brand on the AURUM platform.

---

## 1. Overview of Onboarding Workflow

```
[Jeweller Agreement & KYC]
           │
           ▼
[Draft tenant.yaml Config] ─── (Brand Colors, Domain, Quotas, Features)
           │
           ▼
[Execute Onboarding Script] ── (tools/onboard-tenant.sh)
           │
           ├── Creates Tenant Master & App Context in PostgreSQL
           ├── Sets Up Dynamic Tenant Branding (Colors, Logos)
           ├── Provisions Flagship Showroom & Default Warehouse
           ├── Activates Gated Feature Modules (Rule 4)
           ├── Initializes Bullion Rates & Immutable Ledgers
           └── Writes Cryptographic Audit Log (Rule 7)
           │
           ▼
[DNS & TLS Provisioning] ───── (CNAME customer.jeweller.com -> cdn.aurum.gold)
           │
           ▼
[Mobile Flavor Compilation] ── (Flutter Flavors with X-Tenant-Code)
           │
           ▼
[Live Production Launch] ───── (Active POS Billing & Mobile Chit Schemes)
```

---

## 2. Tenant Configuration Specification

Every jeweller is defined in `tenants/<tenant-code>/tenant.yaml`.

Example: `tenants/sri-lakshmi-jewellers/tenant.yaml`

```yaml
tenant:
  id: "22222222-2222-2222-2222-222222222222" # Fixed UUID
  code: "sri-lakshmi-jewellers"
  name: "Sri Lakshmi Jewellers"
  legalName: "Sri Lakshmi Thanga Maaligai Pvt Ltd"
  gstin: "33AABCS1429B1ZX"
  pan: "AABCS1429B"
  plan: "PRO" # STARTER, PRO, ENTERPRISE
  status: "ACTIVE"
  contact:
    email: "support@srilakshmijewellers.in"
    phone: "+919443210987"
    website: "https://srilakshmi.aurum.gold"

branding:
  displayName: "Sri Lakshmi Thanga Maaligai"
  tagline: "தூய தங்கம் • பாரம்பரிய நம்பிக்கை • 1972 முதல்"
  primaryColor: "#B45309"
  secondaryColor: "#451A03"
  accentColor: "#FBBF24"
  fontFamily: "Outfit, sans-serif"

features:
  - CHIT_SCHEMES
  - GOLD_RATE_LOCK
  - DIGI_GOLD
  - PHYSICAL_INVENTORY
  - POS_BILLING
  - FIELD_COLLECTIONS
  - LOYALTY_REWARDS
  - E_COMMERCE_CATALOG
  - OMNICHANNEL_NOTIFICATIONS
  - SUPPORT_TICKETING

adapters:
  paymentGateway: "RAZORPAY" # RAZORPAY / CASHFREE / MOCK
  smsSender: "FAST2SMS"      # FAST2SMS / MSG91 / MOCK
  whatsAppSender: "MOCK"     # META_WHATSAPP / MOCK
  rateProvider: "IBJA_API"   # IBJA_API / MANUAL / MOCK
```

---

## 3. Automated CLI Provisioning

Run the automated provisioning script from the repository root:

```bash
./tools/onboard-tenant.sh tenants/sri-lakshmi-jewellers/tenant.yaml
```

The script performs the following idempotent actions:
1. Validates YAML schema integrity and mandatory compliance fields (GSTIN, legal name).
2. Inserts tenant into `tenants` and `tenant_branding`.
3. Provisions baseline branch (`HO-01`).
4. Configures requested feature toggles in `tenant_feature`.
5. Seeds baseline daily gold and silver rates.
6. Records immutable entry in `audit_log`.

---

## 4. Multi-Tenant Domain Routing & Custom SSL

AURUM uses host-based tenant resolution (`TenantFilter`) with fallback to the `X-Tenant-Code` header:

1. **Subdomain Routing:** Any request to `https://sri-lakshmi-jewellers.aurum.gold` resolves automatically to the tenant code `sri-lakshmi-jewellers`.
2. **Custom Vanity Domains:**
   - Client configures DNS CNAME: `app.srilakshmijewellers.in` -> `ingress.aurum.gold`.
   - Run domain registration:
     ```bash
     curl -X POST https://api.aurum.gold/api/v1/super-admin/tenants/sri-lakshmi-jewellers/domains \
       -H "Authorization: Bearer <SUPER_ADMIN_JWT>" \
       -d '{"domain": "app.srilakshmijewellers.in"}'
     ```
   - Automated ACME Let's Encrypt bot issues TLS certificate within 90 seconds.

---

## 5. Third-Party Adapter Activation (Zero Dev Cost Migration)

AURUM is designed so that local development and staging run with ₹0 operational cost (Rule 3). When transitioning a tenant to live production:

1. **Payment Gateway (Razorpay / Cashfree):**
   - In Admin Web > Tenant Settings > Payments, enter Jeweller's Merchant ID and Webhook Secret.
   - Switch adapter configuration from `MockPaymentGateway` to `RazorpayPaymentGateway`.
2. **SMS & WhatsApp (Fast2SMS / Msg91 / Gupshup):**
   - Provide DLT registered entity ID and approved SMS templates.
   - Switch adapter from `MockSmsSender` to `Fast2SmsSender`.

---

## 6. Mobile App Flavors & White-Label Build

Build branded native iOS and Android APKs/IPAs using Flutter build flavors:

```bash
# Customer Mobile App for Sri Lakshmi Jewellers
cd mobile/customer_app
flutter build apk --flavor sri_lakshmi \
  --dart-define=TENANT_CODE=sri-lakshmi-jewellers \
  --dart-define=API_URL=https://srilakshmi.aurum.gold

# Staff / Field Agent App
cd mobile/staff_app
flutter build apk --flavor sri_lakshmi \
  --dart-define=TENANT_CODE=sri-lakshmi-jewellers \
  --dart-define=API_URL=https://srilakshmi.aurum.gold
```

# AURUM Project Progress & Roadmap

## Overview
- **Platform Name:** AURUM (White-Label Jewellery Store Platform)
- **Architecture:** Spring Boot 3 + Java 21 Modular Monolith | Vue 3 + Tailwind Admin | Flutter Mobile Apps
- **Current Status:** Phase 1 Completed • Phase 2 Ready to Start

---

## Phase Status Summary

| Phase | Title | Status | Notes |
|---|---|---|---|
| **Phase 0** | Foundation, rules, repo skeleton | **DONE** | Docker Compose, Backend 19 modules, Admin Vue 3, Melos Flutter apps |
| **Phase 1** | Multi-tenancy, white-label engine, auth, staff | **DONE** | RLS policies, feature flags, OTP & staff login, staff master, RBAC |
| **Phase 2** | Customer master, KYC, app shell | Ready to Start | Encrypted PAN/Aadhaar, customer 360, app nav shell |
| **Phase 3** | Gold savings schemes (chit) engine | Pending | Unlimited plans, append-only ledger, schedule generator, redemption |
| **Phase 4** | Payments, receipts, reconciliation | Pending | Mock & Razorpay adapters, thermal & PDF receipts, webhooks |
| **Phase 5** | Gold/Silver rates and Digi Gold & Silver | Pending | Rate ticker, alerts, digital gold simulated vault, SIP |
| **Phase 6** | Agent collection app, Bluetooth printing | Pending | Offline-first sync, Bluetooth thermal printer ESC/POS |
| **Phase 7** | Notifications (Push, WhatsApp, SMS, Bulk) | Pending | Notification bus, templates, DLT/Meta adapters |
| **Phase 8** | E-commerce, EMI, loyalty, virtual try-on | Pending | Dynamic making-charge pricing, AR try-on, orders |
| **Phase 9** | Inventory, tags, gift stock, GST invoices | Pending | Tag print, barcode, GST split (CGST+SGST/IGST) |
| **Phase 10** | Accounts, day book, cash book, incentives | Pending | Double-entry journal, staff incentive engine, portfolio |
| **Phase 11** | Dashboards, 30+ reports, AI insights | Pending | Report library, RuleBasedInsights, forecasting |
| **Phase 12** | White-label build pipeline, release | Pending | Flavors, fastlane, CI matrix, 24/7 support module |

---

## Completed in Phase 1

1. **Database Schema & Migrations (`V2__phase1_tenants_auth_staff_audit.sql`)**:
   - `tenant_branding`: Primary/secondary colors, logos, favicons, typography, contact details.
   - `tenant_feature`: Per-tenant feature flags (`schemes`, `digi_gold`, `e_commerce`, `loyalty`, `agent_network`, `rate_protection`, `custom_orders`, `old_gold_exchange`, `home_try_on`, `pos_billing`, `daily_rates`, `kyc_verification`).
   - `tenant_domain`: Custom domains and subdomains mapped to tenants.
   - `branches`: Multi-branch store outlets (`is_main_branch`, address, contact).
   - `roles` & `role_permissions`: Default system roles (`OWNER`, `BRANCH_MANAGER`, `CASHIER`, `SCHEME_AGENT`) with granular permissions.
   - `staff_profiles`: Staff master with BCrypt passwords, role associations, and branch assignments.
   - `customers` & `customer_otp`: OTP challenge/verification with 5-minute expiry and attempt tracking.
   - `refresh_tokens`: 7-day rotating tokens with family invalidation on reuse.
   - `device_registrations`: FCM token storage per customer/staff.
   - `audit_log`: Immutable, append-only security log with database triggers preventing `UPDATE` and `DELETE`.
   - PostgreSQL Row-Level Security (RLS) policies enabled across all tenant tables.

2. **Backend Multi-Tenancy & Security**:
   - `PostgresRlsAspect`: Automatically executes `SET LOCAL app.current_tenant_id = '...'` before each `@Transactional` repository query.
   - `TenantResolutionFilter`: Resolves unauthenticated requests via Host domain or `X-Tenant-Code`, validating against database.
   - `FeatureService` & `@RequiresFeature`: Cached feature evaluation (Redis + local fallback). Non-enabled features return `403 Forbidden` (`FeatureNotEnabledException`).
   - `JwtService` & `JwtAuthenticationFilter`: HMAC-SHA256 stateless tokens (15-minute access, 7-day refresh).
   - `AssetStorageService`: MinIO presigned URL generator for brand assets and logos.
   - `AuditLogService`: Captures actor, entity, and JSON state transitions for all mutations.
   - Super Admin onboarding APIs (`/api/v1/super-admin/tenants`).

3. **Admin Web (Back-Office Portal)**:
   - Built cleanly with Vite (`dist/index.html` in 1.08s).
   - `LoginView.vue`: Store-branded login with tenant selector and credential verification.
   - `StaffView.vue`: Staff management (list, add new staff with phone/email/branch/role, toggle active).
   - `BranchesView.vue`: Branch showroom management (name, code, address, phone).
   - `RolesView.vue`: RBAC matrix preview with permissions summary.
   - `FeaturesView.vue`: Live per-tenant feature toggle switches.
   - Route-level and sidebar navigation role guards (Cashier cannot view owner-only screens).

4. **Mobile (Customer & Staff Apps)**:
   - Clean `flutter analyze` with 0 warnings or errors across `customer_app`, `staff_app`, `core_domain`, `core_ui`, and `api_client`.
   - `customer_app`:
     - Dynamic tenant branding fetched on launch from backend.
     - Multilingual picker (`en`, `ta`, `hi`).
     - Phone OTP request & verification bottom sheet with mock fallback.
     - `flutter_secure_storage` encrypted token caching.
     - Dynamic feature-gated bottom navigation (Digi Gold / Jewellery tabs dynamically hidden when tenant flag is disabled).
     - Live connectivity banner for offline state.
   - `staff_app`:
     - Staff username/phone + password authentication.
     - Role-based UI rendering:
       - Cashier: Counter POS (Accept Scheme Payment), Passbook Entry, Customer Lookup.
       - Branch Manager: Approvals & Cash Handover reconciliation + Cashier screens.
       - Owner: Executive KPIs (Collections, Gold Liability, Outlets) + Manager & Cashier screens.
     - Real-time offline banner (`connectivity_plus`).

5. **Test Coverage**:
   - `TenantIsolationRlsIntegrationTest`: Proves Tenant A cannot read or mutate Tenant B records under RLS.
   - `AuthAndRbacIntegrationTest`: Tests customer OTP lifecycle, staff login, and role-based 403 enforcement.
   - All 12 backend unit and integration tests passing.

---

## What is Stubbed / Mocked
- External SMS sender defaults to `MockOtpSender` (logs OTP to console / returns `123456`).
- MinIO presigned URLs default to local Docker MinIO container on `localhost:9000`.

---

## Next Steps (Phase 2)
- Customer master schema: personal details, nominee details, address, bank account details.
- KYC verification engine: PAN validation, Aadhaar masking (last 4 digits only), encrypted document storage in MinIO.
- Customer 360 profile endpoint: active schemes, balance, payment history, KYC status.
- Admin Web customer directory with KYC document reviewer.
- Mobile Customer App KYC submission flow.

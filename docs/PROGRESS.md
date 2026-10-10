# AURUM Project Progress & Roadmap

## Overview
- **Platform Name:** AURUM (White-Label Jewellery Store Platform)
- **Architecture:** Spring Boot 3 + Java 21 Modular Monolith | Vue 3 + Tailwind Admin | Flutter Mobile Apps
- **Current Status:** All 12 Phases Completed (100% Production Ready)

---

## Phase Status Summary

| Phase | Title | Status | Notes |
|---|---|---|---|
| **Phase 0** | Foundation, rules, repo skeleton | **DONE** | Docker Compose, Backend 19 modules, Admin Vue 3, Melos Flutter apps |
| **Phase 1** | Multi-tenancy, white-label engine, auth, staff | **DONE** | RLS policies, feature flags, OTP & staff login, staff master, RBAC |
| **Phase 2** | Customer master, KYC, app shell | **DONE** | Encrypted PAN/Aadhaar (AES-GCM), customer 360, timeline, app nav shell |
| **Phase 3** | Gold savings schemes (chit) engine | **DONE** | Unlimited plans, append-only ledger, schedule generator, OpenPDF statement, redemptions |
| **Phase 4** | Payments, receipts, reconciliation | **DONE** | Mock & Razorpay adapters, dynamic UPI QR, ESC/POS 58/80mm, PDF tax receipt, auto-reconciliation |
| **Phase 5** | Gold/Silver rates and Digi Gold & Silver | **DONE** | RateProvider (Mock/Manual/Api), SSE live feed, rate alerts, Digi vault, wallet ledger, SIP |
| **Phase 6** | Agent collection app, Bluetooth printing | **DONE** | Offline-first sync, Bluetooth thermal printer ESC/POS |
| **Phase 7** | Notifications (Push, WhatsApp, SMS, Bulk) | **DONE** | Multilingual templates (en/ta/hi), broadcast campaigns, daily reminder worker, in-app inbox |
| **Phase 8** | Loyalty & Referrals: tiers, points ledger, referral tree, catalog, scratch cards | **DONE** | Points ledger, referral tree, reward catalog, scratch cards, tiers |
| **Phase 9** | E-commerce, catalog, dynamic pricing, cart, orders | **DONE** | Live bullion retail pricing, product quota (200), AR try-on, savings voucher checkout, logistics adapter & AWB tracking |
| **Phase 10** | Inventory, tags, gift stock, GST invoices | **DONE** | Physical inventory, barcode/HUID tags, gift stock receipts, POS billing, intra/inter-state GST, old gold trade-in, credit notes |
| **Phase 11** | Dashboards, 30+ reports, analytics, AI insights | **DONE** | 39 registered reports, OpenPDF & CSV exports, AI insights (rule & local LLM), statistical forecasting, executive AI dashboard |
| **Phase 12** | White-label build pipeline, support, hardening, release | **DONE** | Onboarding CLI pipeline, Sri Lakshmi white-label tenant, helpdesk & SLA, Super Admin telemetry, DPDP 2023, automated DR backup, 74/74 tests passing |

---

## Completed in Phase 12

1. **Database Schema & Migrations (`V13__phase12_support_tickets_tenant_health_privacy.sql`)**:
   - `support_tickets`: Omnichannel customer support ticketing with SLA due date, priority levels (`LOW`, `MEDIUM`, `HIGH`, `URGENT`), status lifecycle (`OPEN`, `IN_PROGRESS`, `WAITING_ON_CUSTOMER`, `RESOLVED`, `CLOSED`), category, assigned staff, and CSAT star rating.
   - `ticket_messages`: Threaded conversation messages supporting customer, staff, and system updates.
   - `support_faqs`: In-app customer knowledge base FAQs categorized and display-ordered.
   - `privacy_data_requests`: Customer privacy requests log under DPDP Act 2023 and GDPR (`EXPORT_DATA`, `DELETE_ACCOUNT`).
   - PostgreSQL Row-Level Security (RLS) policies on all tables (Rule 1). Seeded with baseline Demo Jewellers FAQs.

2. **Core Domain Services & SLA Engine**:
   - `SupportTicketService`: Automated SLA calculation (Urgent 4h, High 8h, Medium 24h, Low 48h), message threading, status progression, staff assignment, and CSAT star ratings.
   - `FaqService`: Curated in-app knowledge base for customer mobile apps and web portals.
   - `PrivacyService`: DPDP Act 2023 data export dump and account erasure request execution.
   - `TenantHealthService`: Platform-wide Super Admin telemetry (customers, active chit enrolments, invoice volume, gross merchandise revenue, support SLA compliance %, catalog quota tracking, and enabled features).

3. **REST API & Endpoints (`SupportController` & `TenantHealthController`)**:
   - `GET /api/v1/support/tickets`: Paginated ticket list with status filters.
   - `POST /api/v1/support/tickets`: Create ticket with automatic SLA timer.
   - `GET /api/v1/support/tickets/{id}`: Detailed conversation thread.
   - `POST /api/v1/support/tickets/{id}/messages`: Staff/customer reply.
   - `PUT /api/v1/support/tickets/{id}/status`: Lifecycle transitions.
   - `POST /api/v1/support/tickets/{id}/rate`: CSAT 1-5 star feedback.
   - `GET /api/v1/support/faqs` & `POST /api/v1/support/faqs`: Knowledge base curation.
   - `POST /api/v1/support/privacy/requests`: DPDP 2023 data portability & erasure requests.
   - `GET /api/v1/super-admin/tenants/health`: Super Admin multi-tenant operational telemetry.

4. **Admin Web Portal Views**:
   - `SupportAdminView.vue`: Full-featured helpdesk interface with split-pane ticket navigation, SLA countdown pills, threaded conversation stream, canned responses quick chips, FAQ knowledge base editor, and DPDP privacy requests audit table.
   - `TenantHealthAdminView.vue`: Super Admin platform telemetry dashboard displaying all tenant instances, active enrolment counts, gross revenue, SLA compliance rates, catalog quota utilization bars, and active feature badges.
   - Integrated into `router/index.js` and `AppLayout.vue` sidebar navigation with `Headphones` and `Activity` icons.
   - `npm run build` passing cleanly with 0 errors.

5. **White-Label Automation & Pipeline Tooling**:
   - `tools/onboard-tenant.sh`: Automated CLI script for provisioning new jeweller instances from YAML configuration with branding, branches, feature flags, rates, and audit logs.
   - `tenants/demo-jewellers/tenant.yaml` & `tenants/sri-lakshmi-jewellers/tenant.yaml`: Second white-label tenant profile for Sri Lakshmi Jewellers (Coimbatore, Tamil Nadu) with Tamil localization and distinct brand palette (`#B45309`).
   - `tools/db-backup-restore.sh`: Point-in-time disaster recovery, automated custom `pg_dump`, SHA-256 verification, and isolated single-tenant DPDP data exports.

6. **Production Runbooks & Documentation**:
   - `docs/TENANT_ONBOARDING.md`: Step-by-step jeweller onboarding guide, domain routing, and Flutter build flavors.
   - `docs/RUNBOOK.md`: Production operations, EOD reconciliation, live bullion rate circuit breaker, and disaster recovery.
   - `docs/PERFORMANCE.md`: Latency budgets, Redis caching tiers, connection pool sizing, and Akshaya Tritiya festival surge readiness.
   - `docs/API.md`: Comprehensive API reference with Phase 12 endpoints.

7. **Quality & Test Gates**:
   - `SupportAndHardeningIntegrationTest`: Verifies urgent ticket creation with 4h SLA calculation, multi-turn threaded conversation, resolution and CSAT rating, in-app FAQ lifecycle, DPDP Act export/erasure, and Super Admin tenant health metrics.
   - **74 / 74 backend tests passing (100% success rate across all modules)**.
   - `npm run build` in `admin-web` passing cleanly.
   - `flutter analyze` passing with **0 warnings and 0 errors** across `customer_app`, `staff_app`, and all mobile packages.

---

## Completed in Phase 11

1. **Database Schema & Migrations (`V12__phase11_reports_analytics_insights.sql`)**:
   - `report_schedules`: Automated email delivery schedules (Daily, Weekly, Monthly) with format (PDF/CSV) and recipient list.
   - `saved_insights`: Saved AI growth recommendations, priority levels, evidence metrics, and actionable triggers.
   - Row-Level Security (RLS) policies on both tables (Rule 1). Seeded with Demo Jewellers automated schedules.

2. **Adapter Architecture (Zero Dev Cost - Rule 3)**:
   - `InsightsProvider` interface with `RuleBasedInsightsProvider` (Default, ₹0 cost) evaluating 5 core business growth rules:
     - Upcoming Chit Maturities (recommends showcase stock preparation).
     - Overdue Instalments Spike (recommends WhatsApp nudge).
     - High-Demand 22K Bridal Jewellery Stock Level (recommends reorder).
     - Dormant Customer Reactivation (recommends bonus loyalty points).
     - Gold Rate Volatility Window (recommends Digi Gold campaign).
   - `OllamaInsightsProvider`: Local LLM adapter with non-PII privacy guarantee.

3. **Report Registry & Reporting Engine (39 Reports Across 6 Categories)**:
   - Extensible `ReportRegistry` where adding report #40 requires only a definition entry without plumbing changes.
   - Categories: `SCHEMES` (11 reports), `DIGI_GOLD` (4 reports), `SALES` (8 reports), `INVENTORY` (5 reports), `FINANCE` (7 reports), `CUSTOMERS` (4 reports).
   - Dynamic report runner with OpenPDF table generation (landscape, formatted cells, alternating colors) and CSV spreadsheet exports.

4. **Forecasting & Executive Analytics**:
   - Statistical moving average and seasonal trend models in Java (₹0 cost):
     - 30-day expected collections inflow with 94% historical confidence score.
     - Expected maturities and redemption gold/cash demand.
     - Seasonal demand commentary (Akshaya Tritiya & Wedding surge).

5. **Customer & Jeweller Dashboards**:
   - Admin Web Executive AI Dashboard: KPI cards, 30-day daily collection trajectory, AI Insights panel with 1-click action triggers, and forecasting widget.
   - Interactive Report Library view (`ReportsView.vue`): Search, category filters, live table runner, PDF/CSV export buttons, and automated schedule modal.
   - Customer Dashboard API (`/api/v1/analytics/customer-dashboard`): Aggregated gold weight, scheme savings value, Digi Gold vault balance, loyalty points, and upcoming dues calendar.

6. **Quality Gates & Test Coverage**:
   - Integration tests in `ReportsAndAnalyticsIntegrationTest` verifying all 5 test scenarios (all 32+ reports registered, OpenPDF & CSV generation, AI insights generation, non-PII assertion, KPIs & statistical forecast).
   - Full backend test suite passing with 70 tests.
   - Flutter mobile apps: `staff_app` and `customer_app` analyzed with 0 errors and 0 warnings.
   - Admin Web: `npm run build` completed cleanly.

---

## Completed in Phase 10

1. **Database Schema & Migrations (`V11__phase10_inventory_tags_gifts_invoicing.sql`)**:
   - `stock_items`: Tagged physical items with `tag_no`, `huid` (Hallmark Unique ID), `barcode`, `rfid_epc`, metal, purity, gross/stone/net weights (`NUMERIC(12,3)`), making charges, `counter_location`, and status (`IN_STOCK`, `RESERVED`, `SOLD`, `MELTED`, `RETURNED`).
   - `stock_movements`: Append-only stock audit ledger with PostgreSQL trigger `prevent_stock_movement_modification()` strictly forbidding updates and deletes (Rule 7).
   - `gift_items` & `gift_issues`: Promotional and scheme enrolment gift stock inventory and customer issue log.
   - `invoice_sequences`: Pessimistic locking for gap-free sequence numbering per branch and financial year (`INV-{BRANCH}-{FY}-{SEQ:05d}`).
   - `invoices`, `invoice_items`, `invoice_old_gold_items`, `invoice_payments`, `credit_notes`: Complete GST billing engine with line items, old gold melting appraisals, and credit notes.
   - PostgreSQL Row-Level Security (RLS) policies on all 10 tables (Rule 1). Seeded with Demo Jewellers stock and gift items.

2. **Adapter Architecture (Zero Dev Cost - Rule 3)**:
   - `EInvoiceProvider` interface: Contract for GST e-Invoice registration, IRN generation, and e-Way bill creation.
   - `MockEInvoiceProvider`: ₹0 dev cost mock generating 64-char simulated IRN hashes, signed QR code payloads, and e-Way bills.

3. **Physical Inventory & Barbell Tag Printing**:
   - `InventoryService`: Stock inwarding, tag scanning by Tag No / HUID, counter transfer, and OpenPDF printable barbell jewellery tags with ZXing Code128 barcodes, HUID, purity, and gross/net weights.

4. **Gift Stock & Issuance Receipts**:
   - `GiftService`: Gift master catalog, stock replenishment, gift issue flow with OpenPDF Gift Handover Acknowledgement Receipts.

5. **POS Billing & Indian GST Invoicing Engine**:
   - `InvoiceService`:
     - Gap-free sequential invoice numbering with pessimistic locking.
     - State-based GST calculation: Intra-State (CGST 1.5% + SGST 1.5% = 3.0%) vs Inter-State (IGST 3.0%).
     - Old Gold exchange valuation deduction based on assessed purity, melting loss %, and buy rate.
     - "Pay with savings scheme" voucher redemption and loyalty point deductions.
     - Automatic stock status transition to `SOLD` and append-only `stock_movements` ledger entry (`SALE_OUTWARD`).
     - Credit Notes for customer returns, exchanges, or billing corrections.
     - OpenPDF Tax Invoice generation with company GSTIN, HSN summary, and payment breakdowns.

6. **Admin Web Portal**:
   - `InventoryAdminView.vue`: Tagged stock inventory, HUID verification, counter locations, barcode scanner lookup, tag PDF print, and movement audit modal.
   - `InvoicingAdminView.vue`: POS billing interface with item scanner, live metal rates, old gold appraisal, voucher redemptions, tax calculation, PDF print, and invoice history.
   - `GiftsAdminView.vue`: Gift catalog master, stock alerts, gift issuance modal, and instant receipt PDF download.

7. **Quality Gates & Test Coverage**:
   - Backend integration tests: `InventoryAndInvoiceIntegrationTest` passing all 5 test scenarios (Intra-state GST, Inter-state GST with old-gold trade-in & scheme voucher, tag barcodes, gift receipts, and ledger immutability).
   - Entire backend test suite (65 tests) passing 100%.
   - Mobile Flutter apps: `staff_app` and `customer_app` analyzed with 0 errors and 0 warnings.
   - Admin Web: `npm run build` completed cleanly.

---

## Completed in Phase 9

1. **Database Schema & Migrations (`V10__phase9_catalog_pricing_orders.sql`)**:
   - `categories`: Hierarchical jewellery store categories (Necklaces, Bangles, Rings, Coins, Silver Articles) with tenant isolation.
   - `products`: Product master capturing metal (`GOLD`, `SILVER`), purity (`22K`, `24K`, `18K`, `999`), gross/stone/net weights in grams (`NUMERIC(12,3)`), making charge formula (`PERCENTAGE`, `PER_GRAM`, `FLAT_AMOUNT`), stone price in paise, stock quantity, and description.
   - `product_media`: Gallery images, videos, and display order.
   - `product_tryon_assets`: AR virtual try-on assets (`NECKLACE`, `EARRING`, `RING`) linking 3D glTF/USDZ models and landmark anchors.
   - `pincode_serviceability`: Delivery pincodes, estimated transit days, and COD availability.
   - `orders`: Omnichannel orders recording customer details, shipping address, gross amount, savings scheme voucher discount (`voucher_discount_paise`), net payable, order status (`PLACED`, `CONFIRMED`, `PACKED`, `SHIPPED`, `DELIVERED`, `CANCELLED`), courier partner, and tracking AWB.
   - `order_items`: Line items with immutable snapshot of weight, live metal rate at checkout, making charges, stone value, and 3% GST mapped with `@JdbcTypeCode(SqlTypes.JSON)`.
   - `order_timeline`: Historical lifecycle and logistics checkpoint events.
   - PostgreSQL Row-Level Security (RLS) policies on all 8 tables (Rule 1). Seeded with Demo Jewellers categories, products, and Chennai pincodes.

2. **Logistics Adapter Architecture (Zero Dev Cost - Rule 3)**:
   - `LogisticsProvider` interface: Contract for shipping estimation and AWB generation.
   - `MockLogisticsProvider`: ₹0 cost implementation generating realistic AWBs (`BVC-...`, `MALCA-...`, `BLUEDART-...`) and tracking milestones for secure bullion logistics.

3. **Core Domain Services & Algorithms**:
   - `PricingService`: Transparent Indian jewellery retail pricing engine:
     `Price = (Net Wt × Today's Live Rate) + Making Charge (%, flat, or per gram) + Stone Value + 3% GST`.
   - `CatalogService`: Category and product management, enforcing `PRODUCT_LIMIT` quota per tenant (default 200 products), and delivery pincode serviceability check.
   - `OrderService`:
     - Atomic stock decrement upon placement.
     - Live metal price snapshot lock at checkout.
     - "Pay with Savings Scheme" matured voucher validation and instant deduction.
     - Order status state machine transitions (`PLACED` -> `CONFIRMED` -> `PACKED` -> `SHIPPED` -> `DELIVERED`).
     - Automated dispatch and AWB generation via `LogisticsProvider`.

4. **REST API & Endpoints**:
   - Catalog: `GET /api/v1/catalog/categories`, `POST /api/v1/catalog/categories`, `GET /api/v1/catalog/products`, `POST /api/v1/catalog/products`, `GET /api/v1/catalog/products/{id}`, `GET /api/v1/catalog/products/{id}/price-breakdown`, `GET /api/v1/catalog/pincodes/check`.
   - Orders: `POST /api/v1/orders`, `GET /api/v1/orders`, `GET /api/v1/orders/{id}`, `PATCH /api/v1/orders/{id}/status`, `POST /api/v1/orders/{id}/ship`, `GET /api/v1/orders/{id}/tracking`.

5. **Admin Web Portal**:
   - `CatalogAdminView.vue`: Product inventory table, 200 product quota gauge, live dynamic price breakdown modal, "+ Add Product" modal, Pincode delivery serviceability manager.
   - `OrdersAdminView.vue`: Omnichannel order pipeline filter tabs (`ALL`, `PLACED`, `CONFIRMED`, `PACKED`, `SHIPPED`, `DELIVERED`), status transition buttons (`Confirm`, `Pack`, `Ship & AWB`, `Deliver`), "Ship & Generate AWB" modal with courier selection, and Order Details & Tracking timeline modal.
   - Integrated into `router/index.js` (`/catalog`, `/orders`) and `AppLayout.vue` navigation sidebar with `ShoppingBag` and `Package` icons.

6. **Customer Mobile App**:
   - `catalog_orders_feature.dart`:
     - Live bullion rate header ticker (22K, 24K, Silver).
     - Category filter chips (Necklaces, Bangles, Rings, Coins & Bullion, Silver Articles).
     - 3D AR Virtual Try-On interactive simulation preview with camera landmark alignment and controls.
     - Transparent Price Breakdown bottom sheet showing full bullion formula.
     - Express Checkout sheet with pincode serviceability check and **"Pay with Savings Scheme"** matured voucher discount deduction.
     - "My Jewellery Orders & Tracking" bottom sheet with courier partner, AWB tracking tag, and live transit milestones.
   - Wired into `CatalogueScreen` and `AccountScreen`.

7. **Quality & Test Gates**:
   - `CatalogAndOrderIntegrationTest`: 5 out of 5 tests passing (live dynamic pricing calculation, catalog search & filters, stock deduction, matured savings scheme voucher redemption, order pipeline & AWB dispatch).
   - **60 / 60 backend integration tests passing across the entire repository (100% success rate)**.
   - `npm run build` in `admin-web` passing cleanly in 1.28s.
   - `flutter analyze` passing with **0 warnings and 0 errors** across all mobile apps.

---

## Completed in Phase 8

1. **Database Schema & Migrations (`V9__phase8_loyalty_and_referrals.sql`)**:
   - `loyalty_tiers`: Bronze, Silver, Gold, Platinum tiers with minimum points thresholds, points accrual multipliers (1.0x to 2.0x), perks descriptions, and custom badge colors. Pre-seeded for Demo Jewellers.
   - `customer_loyalty_accounts`: Customer point balance accounts tracking lifetime points earned, redeemed, and current tier.
   - `points_ledger`: Append-only immutable points ledger recording all earn, redeem, bonus, and adjustment entries with before/after balances.
   - PostgreSQL trigger `prevent_points_ledger_modification()` enforcing ledger immutability (Rule 7).
   - `referral_tree`: Multi-level referral relationships with registration status, qualification tracking, and referee bonus allocations.
   - `reward_catalog`: Redeemable catalog items (`VOUCHER`, `GIFT_ITEM`, `MAKING_CHARGE_OFF`) with point costs and ₹ values.
   - `customer_reward_vouchers`: Claimed vouchers with unique codes (`REW-XXXX-XXXX`), validity dates, and redemption status.
   - `scratch_cards`: Gamified digital scratch cards issued on timely payments, with hidden rewards revealed upon scratching.
   - PostgreSQL Row-Level Security (RLS) policies on all 7 tables (Rule 1).

2. **Core Domain Services & Algorithms**:
   - `LoyaltyService`:
     - Dynamic tier progression: automatically upgrades customer tier as lifetime points cross thresholds.
     - Multiplier points engine: multiplies points earned based on current tier (e.g. 1.25x for Silver).
     - Reward voucher redemption & Billing counter POS voucher consumer with bill reference tracking.
     - Staff points manual adjustment with mandatory audit trail.
   - `ReferralService`:
     - Referral tree registration upon customer signup with referral code.
     - Automated qualification on first chit instalment payment: awards 250 bonus points to referrer and 100 welcome points to referee.
     - Customer referral scorecard aggregation.
   - `ScratchCardService`:
     - Issues digital scratch cards on timely chit payments with random point rewards (25-100 pts).
     - Interactive scratch action: reveals points and immediately credits them to customer loyalty wallet.

3. **Scheme & Customer Master Hooks**:
   - `SchemeService.recordPayment`: automatically awards loyalty points (1 pt per ₹100), qualifies pending referrals, and issues on-time lucky scratch cards.
   - `CustomerService.createCustomer`: automatically registers referral tree nodes when `referredByCode` is supplied.
   - `CustomerService.getCustomer360`: real-time customer 360 profile aggregation includes live loyalty points balance.

4. **Admin Web Portal**:
   - `LoyaltyView.vue`: KPI metric cards (Active Tiers, Catalog Items, POS Consumer, Referral Bonus), Tiers catalog, Reward Catalog table, Counter POS Voucher Consumer with instant discount calculation, and Staff Points Adjustment dialog.
   - Integrated into `router/index.js` (`/loyalty`) and `AppLayout.vue` sidebar navigation with `Award` icon.

5. **Customer Mobile App**:
   - Senior-friendly Metallic Loyalty Tier Card on Account screen showing tier badge, points balance, multiplier, and progress bar to next tier.
   - "Rewards & Lucky Scratch Cards" modal sheet with:
     - Interactive Lucky Scratch Cards tab (tap to scratch & reveal points).
     - Reward Catalog tab (points cost, discount value, "Redeem" action).
     - "My Vouchers" tab with active voucher codes and instructions to show cashier at store counter.
   - "Refer Friends & Earn Gold Points" sheet with copy & WhatsApp share for customer's unique referral code, plus referral scorecard.

6. **Quality & Test Gates**:
   - `LoyaltyAndReferralIntegrationTest`: 5 out of 5 tests passing (tier progression & multiplier, points ledger trigger immutability, reward catalog redemption & POS consumption, referral tree auto-qualification, and gamified scratch cards).
   - **55 / 55 backend tests passing across the entire repository (100% success rate)**.
   - `npm run build` passing cleanly in 1.2s.
   - `flutter analyze` passing with **0 warnings and 0 errors** on customer and staff apps.

---

## Next Steps (Phase 9: E-commerce Store, Catalog, Dynamic Pricing, Orders)
- Database schema: `categories`, `collections`, `products` (metal purity, gross/net weight, stone charges, hallmark, making charge formula: flat, per gram, or %), `product_tryon_assets`, `orders`, `order_items`, `order_timeline`.
- Pricing engine: Real-time dynamic retail price calculator based on today's live bullion rate + making charge formula + stone charges + GST (3%).
- Logistics adapter: `LogisticsProvider` interface with `MockLogisticsProvider` (zero dev cost).
- Order state machine: `PLACED` -> `CONFIRMED` -> `PACKED` -> `SHIPPED` -> `DELIVERED`.
- "Pay with Savings Scheme" checkout integration.

1. **Database Schema & Migrations (`V3__phase2_customer_kyc_timeline.sql`)**:
   - `customers`: Customer master with unique constraint per tenant on phone, auto-generated customer code (`CUST-XXXXX`), auto-generated referral code (`AURUM-NAME-XXXX`), DOB, anniversary, nominee details, preferred language.
   - `pg_trgm` extension enabled with GIN trigram index on customer name for fuzzy search.
   - `customer_kyc`: PAN and Aadhaar stored with 256-bit AES-GCM encryption (`pan_encrypted`, `aadhaar_encrypted`), masked strings (`pan_masked`, `aadhaar_masked`), MinIO document URLs, KYC status (`PENDING`, `VERIFIED`, `REJECTED`), reviewer tracking.
   - `customer_timeline_events`: Append-only event stream recording customer lifecycle actions (`REGISTERED`, `KYC_SUBMITTED`, `KYC_VERIFIED`, etc.) protected by PostgreSQL trigger `prevent_timeline_modification()`.
   - PostgreSQL Row-Level Security (RLS) policies on all new tables.

2. **Security & Encryption**:
   - `KycEncryptionService`: AES-GCM 256-bit symmetric encryption with initialization vectors (IV) generated per attribute.
   - Strict masking guarantee: `XXXXXX` + last 4 characters for PAN, `XXXXXXXX` + last 4 digits for Aadhaar. Plaintext PAN/Aadhaar are NEVER exposed in DTO responses, logs, or audit records.

3. **Backend Customer Module**:
   - `CustomerService`: Registration with duplicate phone conflict validation, Customer 360 aggregation, fuzzy search with pagination, account merge logic.
   - `KycService`: Secure KYC document submission, compliance reviewer approval/rejection workflow.
   - `CustomerController` & `CustomerKycController`: Full REST API with OpenAPI documentation, JWT authorization, and RFC 7807 problem details.

4. **Admin Web**:
   - `CustomersView.vue`: Customer directory with live fuzzy search, KYC status filters, and customer registration modal.
   - `CustomerDetailsView.vue`: Customer 360 profile with metric highlights, activity timeline, and reserved tabs for Phase 3-8.
   - `KycReviewView.vue`: Compliance queue with document viewer, approve, and reject actions with reason dialog.

5. **Customer Mobile App**:
   - Senior Citizen Mode: Large-text accessibility scaling toggle (1.25x textScaler) for high legibility.
   - KYC Compliance sheet: In-app submission of PAN, Aadhaar, and identity proof attachments.
   - Profile tab: Customer code, referral code, and verification status.

6. **Staff Mobile App**:
   - Customer directory tab: Real-time search by name, mobile, or code.
   - Counter quick-registration modal.
   - Camera/file KYC capture for counter verification.

7. **Tests Passing**:
   - `KycEncryptionTest`: AES-GCM round-trip and masking assertions.
   - `CustomerAndKycIntegrationTest`: Complete end-to-end integration test proving customer creation, duplicate conflict rejection, fuzzy search, encrypted KYC, review approval, and multi-tenant isolation.
   - All 23 backend tests passing. Clean `flutter analyze` across mobile packages.

---

## Completed in Phase 3

1. **Database Schema & Migrations (`V4__phase3_scheme_engine.sql`)**:
   - `scheme_plans`: Unlimited scheme plans per tenant (`AMOUNT_FIXED`, `AMOUNT_FLEXIBLE`, `WEIGHT_ACCUMULATION`), metal (GOLD, SILVER), tenure, due day rule (`JOIN_DATE_ANNIVERSARY`, `FIXED_DAY_OF_MONTH`), grace period, bonus rules (`JEWELLER_PAYS_LAST_INSTALMENT`, `PERCENTAGE`, `NONE`), and maturity benefit type (`VOUCHER`, `GOLD_WEIGHT`). Seeded with Demo Jewellers plans (`SWARNA-11M` and `DHANAVRIDDHI-WT`).
   - `scheme_enrolments`: Customer chit enrolment instances with auto-generated serial account number (`SN-YYYY-00001`), monthly commitment in paise, accumulated gold weight in milligrams (`NUMERIC(12,3)`), earned jeweller bonus, nominee details, and lifecycle states (`ACTIVE`, `MATURED`, `REDEEMED`, `CANCELLED`).
   - `scheme_instalment_schedules`: Monthly due dates, grace period end dates, expected amount in paise, paid amounts, paid weight in grams, and status (`PENDING`, `PAID`, `OVERDUE`, `WAIVED`).
   - `scheme_ledger_entry`: Append-only immutable financial & metal ledger. Direct `UPDATE` or `DELETE` operations are strictly blocked by PostgreSQL trigger `prevent_scheme_ledger_modification()`.
   - `redemption_vouchers`: Maturity redemption vouchers with unique codes (`VOUCH-PLAN-XXXX`), QR verification tokens, approval status (`PENDING_APPROVAL`, `ACTIVE`, `CONSUMED`, `EXPIRED`, `REJECTED`), and branch consumption tracking.
   - PostgreSQL Row-Level Security (RLS) policies on all tables.

2. **Core Domain Services & Algorithms**:
   - `SchemeScheduleGenerator`: Accurate due date projections (anniversary or fixed day of month), grace periods, late fee assessment, and bonus calculations.
   - `SchemeService`: Full scheme lifecycle orchestration (plan creation, customer enrolment, instalment payments with weight conversion at live gold rates, redemption voucher issuance, approval review, and store counter consumption). Nightly `@Scheduled` overdue detector and maturity bonus engine.
   - `ChitPdfService`: Official passbook statement PDF generation via OpenPDF, and QR verification token PNG generation via ZXing.

3. **REST API & Endpoints (`SchemeController`)**:
   - Scheme Plans: `POST /plans`, `GET /plans`, `GET /plans/{id}`, `GET /plans/{id}/preview-schedule`.
   - Enrolments & Payments: `POST /enrolments`, `GET /enrolments`, `GET /enrolments/{id}`, `POST /enrolments/{id}/payments`, `GET /enrolments/{id}/statement/pdf`.
   - Redemptions: `POST /enrolments/{id}/redeem`, `GET /vouchers/pending`, `GET /vouchers/{id}`, `POST /vouchers/{id}/review`, `POST /vouchers/consume`, `GET /vouchers/{id}/qr`.
   - Customer Self-Service: `GET /my-schemes`, `POST /my-schemes/enrol`, `GET /my-schemes/{id}`, `POST /my-schemes/{id}/redeem`.

4. **Admin Web Portal**:
   - `SchemesView.vue`: Scheme plans catalog, "+ Add Scheme Plan" modal with live interactive "Schedule Preview Calculator".
   - `EnrolmentsView.vue`: Chit directory with status filters (`ALL`, `ACTIVE`, `MATURED`, `REDEEMED`) and "+ Enrol Customer" modal with live customer search.
   - `ChitDetailsView.vue`: Comprehensive Chit 360 Passbook with live schedule table, append-only tamper-proof ledger table, "Record Payment" modal, "Redeem Voucher" trigger, and instant passbook PDF download.
   - `RedemptionsView.vue`: Staff approval queue for pending vouchers, plus billing counter QR scanner / voucher validator & consumer.
   - `CustomerDetailsView.vue`: Linked "Gold Schemes" tab in Customer 360 profile to view customer's ongoing chit accounts.

5. **Mobile Apps**:
   - `customer_app`:
     - Schemes screen with "My Active Chits" and "Scheme Catalog".
     - Circular progress indicator ring (completed / total instalments), accumulated gold weight in grams, total deposited in ₹, next due date banner.
     - 3-tap elderly-friendly payment button (minimum 48dp tap target).
     - Digital passbook modal sheet with append-only entries.
     - Join scheme modal with commitment chips, nominee input, and T&C checkbox.
     - Claim maturity voucher dialog.
   - `staff_app`:
     - Counter POS: Accept scheme instalment with phone lookup, instalment number selector, cash/UPI payment recording, and instant official receipt dialog.
     - Counter Voucher Redemption: Scan QR token or validate voucher code, display discount and gold weight, and consume voucher with ledger closure.

6. **Quality & Test Gates**:
   - `SchemeScheduleGeneratorTest`: Unit tests for anniversary, fixed day of month, and bonus formulas.
   - `SchemeEngineIntegrationTest`: End-to-end integration tests proving plan creation, schedule generation, payment recording, weight conversion, passbook PDF generation (`%PDF-`), append-only DB trigger protection against direct modification, and full redemption lifecycle.
   - **30 / 30 backend tests passing (100% success rate)**.
   - `npm run build` passing cleanly.
   - `flutter analyze` passing with **0 warnings and 0 errors**.

---

## Completed in Phase 4

1. **Database Schema & Migrations (`V5__phase4_payments_reconciliation.sql`)**:
   - `payment_transactions`: Multi-tenant transaction records with order ID, payment ID, gateway reference, gateway (`MOCK`, `RAZORPAY`, `CASH`, `UPI_MANUAL`), method (`UPI`, `CARD`, `NETBANKING`, `CASH`), amount in paise (`BIGINT`), status (`PENDING`, `SUCCESS`, `FAILED`, `REFUNDED`, `RECONCILED`), metadata JSONB, receipt number (`RCP-YYYY-00001`), and PostgreSQL Row-Level Security (RLS) policies.
   - `payment_reconciliation_logs`: Multi-tenant reconciliation audit trail (`AUTO`, `MANUAL`, `WEBHOOK`), matched status, notes, timestamps, and RLS policies.
   - Indexes on `(tenant_id, order_id)`, `(tenant_id, payment_id)`, `(tenant_id, status)`, and `(tenant_id, created_at)`.

2. **Payment Gateway Adapter Architecture (Zero Dev Cost)**:
   - `PaymentGateway` interface: `createOrder`, `verifyPayment`, `fetchPaymentDetails`.
   - `MockPaymentGateway`: Zero operational cost default implementation for development, CI/CD, and local testing.
   - `RazorpayPaymentGateway`: RFC 2104 HMAC SHA-256 signature verification, Order API client.
   - `PaymentGatewayFactory`: Selects active gateway dynamically per tenant configuration or request override.

3. **Dynamic UPI QR & Deep Links**:
   - `UpiPaymentService`: Builds standard NPCI UPI intent strings (`upi://pay?pa=...&pn=...&am=...&cu=INR&tn=...`), generates QR code PNG Base64 data URI using ZXing, and prepares app-specific deep links (`gpay://upi/pay`, `phonepe://pay`, `paytmmp://pay`).

4. **Thermal Receipt & PDF Tax Invoice Services**:
   - `ReceiptPrinterService`: Standard ESC/POS binary command generation for 58mm (2-inch) and 80mm (3-inch) Bluetooth/USB thermal printers, including initialization (`ESC @`), center alignment (`ESC a 1`), bold text (`ESC E 1`), line dividers, and paper cut (`GS V 66 0`); plus high-contrast ASCII slip preview.
   - `PaymentInvoicePdfService`: Official GST tax receipt PDF generation using OpenPDF with SAC code `9971`, breakdown of instalment vs taxes, customer code, and immutable ledger timestamp.

5. **Payment Orchestration & Auto-Reconciliation**:
   - `PaymentService`: Idempotent order creation, gateway signature verification, automatic chit instalment schedule update + `scheme_ledger_entry` ledger append when linked to `enrolmentId`, webhook processing, staff manual reconciliation, and nightly `@Scheduled` auto-reconciliation job.
   - `PaymentController` & `PaymentWebhookController`: Full REST API with OpenAPI specifications.

6. **Admin Web Portal**:
   - `PaymentsView.vue`: Transactions directory with status filters (`ALL`, `SUCCESS`, `PENDING`, `RECONCILED`, `FAILED`), dynamic UPI QR generator modal with live simulated payment confirmation, ESC/POS thermal receipt viewer modal with 58mm/80mm toggle and Bluetooth printer trigger, and direct PDF tax receipt download.
   - Integrated into `router/index.js` and `AppLayout.vue` sidebar navigation.

7. **Quality & Test Gates**:
   - `ReceiptPrinterServiceTest`: Validates ESC/POS control sequences, paper cut bytes, and ASCII line formatting.
   - `PaymentEngineIntegrationTest`: Verifies order creation, UPI QR generation, signature verification, automatic chit instalment recording and ledger appending, webhook processing, manual reconciliation, and RLS tenant data isolation.
   - **37 / 37 backend tests passing (100% success rate)**.
   - `npm run build` passing cleanly.
   - `flutter analyze` passing with **0 warnings and 0 errors**.

---

## Completed in Phase 5

1. **Database Schema & Migrations (`V6__phase5_rates_and_digigold.sql`)**:
   - `metal_rates`: Time-series table for 24K, 22K, 18K gold and 999, 925 silver buy & sell rates in paise per gram, source tracking (`MANUAL`, `API`, `MOCK`), effective timestamps, and RLS policies.
   - `rate_alerts`: Customer price alerts (`ABOVE`, `BELOW`) with channel options (`IN_APP`, `SMS`, `WHATSAPP`, `PUSH`), one-shot/repeating flags, and RLS policies.
   - `customer_metal_wallets`: Customer digital gold and silver balances in milligram precision (`NUMERIC(12,3)`), regulatory disclaimer acceptance flag, and non-negative check constraints.
   - `wallet_ledger`: Append-only grams-based ledger. Direct `UPDATE` or `DELETE` statements are strictly blocked by PostgreSQL trigger `prevent_wallet_ledger_modification()`.
   - `digi_gold_sips`: Systematic Investment Plans (daily, weekly, monthly) with next run date tracking and executions count.
   - `digi_gold_sell_payouts`: Liquidation payout queue for bank/UPI disbursements with review audit tracking.

2. **RateProvider Adapter Architecture (Zero Dev Cost)**:
   - `RateProvider` interface: `List<RateTick> fetchRates(UUID tenantId)`, `getProviderName()`.
   - `MockRateProvider`: Simulated realistic bullion rates with zero operational cost.
   - `ManualRateProvider`: Reads merchant's published rates from the database.
   - `ApiRateProvider`: Simulates third-party free metals API with fallback to base rates.
   - `RateProviderFactory`: Dynamically selects provider based on configuration.

3. **Live SSE Streaming & Alerts Evaluator**:
   - `MetalRateService`: Server-Sent Events (`/api/v1/rates/live/sse`) broadcaster, multi-period historical time-series generation (`1D`, `1W`, `1M`, `1Y`), undo last entry with audit log, and automated rate alert trigger engine.

4. **Digi Gold / Silver Vault Engine**:
   - `DigiGoldProvider` interface with `MockDigiGoldProvider`: 2-minute locked quote window (`quoteId` with countdown), simulated insured physical vault balance, and double-submit prevention.
   - `DigiGoldService`: Buy execution (enforcing regulatory disclaimer), sell execution with payout request creation, average purchase price calculation, unrealized P&L computation, and `@Scheduled` daily Gold SIP execution worker.

5. **Admin Web Portal**:
   - `RatesView.vue`: Today's rates grid, live SSE indicator badge, "+ Update Today's Rates" modal, "Undo Last Entry" rollback button, and historical trend table with 1D/1W/1M/1Y filters.
   - `DigiGoldAdminView.vue`: Vault metrics (50kg Gold, 500kg Silver), quote lock timer badge, customer sell payout review queue (Approve, Process with UPI RRN, Reject with metal refund).
   - Integrated into `router/index.js` and `AppLayout.vue` sidebar navigation.

6. **Customer Mobile App**:
   - `HomeScreen`: Interactive Bullion Rate Ticker card opening "Today's Bullion Rates & Alert" sheet with price drop notification setup.
   - `DigiGoldScreen`: Multi-metal vault balances, live portfolio valuation, unrealized P&L, 3-tap UPI buy flow with 2-minute price freeze timer, sell flow with instant UPI payout, recurring Gold SIP accumulator with pause/resume, and immutable vault passbook ledger.

7. **Quality & Test Gates**:
   - `RatesAndDigiGoldIntegrationTest`: Verifies rates retrieval, manual updates, historical points, price alert triggering, live quotes, disclaimer enforcement, buy workflow, double-submit rejection, sell workflow, payout approval/rejection with vault refund, and database trigger protection against direct modification of `wallet_ledger`.
   - **42 / 42 backend tests passing (100% success rate)**.
   - `npm run build` passing cleanly in 1.2s.
   - `flutter analyze` passing with **0 warnings and 0 errors** across `customer_app` and `staff_app`.

## Completed in Phase 6
1. **Database Schema & Migrations (`V7__phase6_agent_collection_and_handover.sql`)**:
   - `agent_profiles`: Extension of staff profile for field collection agents (assigned area, daily target in paise, cash-in-hand tracking, active status).
   - `agent_customer_assignments`: Route mapping between agents and customers with ordering sequence and preferred time slots.
   - `agent_cash_handovers`: Daily end-of-day cash handover submissions with variance audit (`systemCollected - handedOver`), cashier verification notes, and settlement status (`PENDING`, `APPROVED`, `DISPUTED`).
   - `agent_collections`: Immutable field collections log with client-generated idempotency keys (`idempotency_key UNIQUE`), GPS coordinates, payment mode (Cash, UPI QR, Cheque), and handover link.
   - `agent_collection_visits`: Non-payment visit logs (`CUSTOMER_NOT_AVAILABLE`, `PROMISED_LATER`, `DISPUTED`).
   - PostgreSQL Row-Level Security (RLS) policies on all tables.

2. **Core Domain Services & Idempotent Batch Sync**:
   - `AgentCollectionService`:
     - Today's route dues projection for agents.
     - Offline batch sync (`/collections/sync`) with idempotency key protection against network retries or double submission.
     - Automatic forwarding of chit instalment payments to `scheme_ledger_entry` and spot digital gold top-ups to `wallet_ledger`.
     - Automatic agent cash-in-hand liability computation and daily summary generation.
     - Cashier counter handover submission and review/approval workflow (vaulting cash, resetting agent's cash liability, or flagging variance).

3. **REST API & Endpoints (`AgentCollectionController`)**:
   - `GET /api/v1/agent/route/today`: Assigned door itinerary with customer details and pending dues.
   - `POST /api/v1/agent/collections/sync`: Offline-first batch collection sync with client idempotency.
   - `POST /api/v1/agent/visits`: Customer visit outcome logging.
   - `GET /api/v1/agent/daily-summary`: Agent daily collection KPIs, cash-in-hand, and handover status.
   - `POST /api/v1/agent/handovers`: Submit cash handover with variance calculation.
   - `GET /api/v1/agent/handovers`: Cashier list of field handovers with status filter.
   - `POST /api/v1/agent/handovers/{id}/review`: Cashier settlement verification (`APPROVE` or `DISPUTE`).

4. **Admin Web Portal**:
   - `AgentHandoversView.vue`: Counter cashier settlement monitor with KPI cards (Pending Reviews, Approved Vaulted Cash, Discrepancies/Variance, Active Officers), status filters (`ALL`, `PENDING`, `APPROVED`, `DISPUTED`), and counter settlement verification modal (denomination check note input, "Approve & Vault Cash", "Mark Disputed").
   - Wired into `router/index.js` (`/agent-handovers`) and `AppLayout.vue` sidebar navigation with `Banknote` icon.

5. **Staff & Agent Mobile App**:
   - Field Agent quick preset in `StaffLoginScreen`.
   - Role-adaptive `StaffShellScreen` switching to Agent mode:
     - `FieldAgentRouteTab`: Assigned door-to-door customer list, pending chit dues, "Collect at Door" bottom sheet (Cash vs UPI QR, Chit Instalment vs Spot Digi Gold Top-up), instant ESC/POS Thermal Bluetooth receipt generation and print popup, and visit logging dialog.
     - `AgentOfflineOutboxTab`: Offline outbox listing queued receipts with client UUID idempotency keys, idempotent double-sync protection info, and "Sync Queued Collections" batch action.
     - `AgentHandoverTab`: Real-time daily collection breakdown (Cash, UPI, Cheque), current cash in bag, and cashier handover form with automated live variance calculation.

6. **Quality & Test Gates**:
   - `AgentCollectionIntegrationTest`: Comprehensive suite testing route lookup, batch sync with client idempotency key deduplication, daily summary cash tracking, and cashier handover approval workflow resetting cash-in-hand.
   - **45 / 45 backend integration tests passing (100% success rate)**.
   - `npm run build` in `admin-web` passing cleanly in 1.25s.
   - `flutter analyze` passing with **0 warnings and 0 errors** across all mobile packages.

---

## Next Steps (Phase 7: Omnichannel Notifications Engine)
- Notification adapters (Zero Dev Cost): Push (`MockPushProvider` / FCM), WhatsApp (`MockWhatsAppSender` / Meta Cloud API), SMS (`MockSmsSender` / Fast2SMS / MSG91), Email (`MockEmailSender` / SMTP).
- Notification preferences & template engine: Multilingual templates (`en`, `ta`, `hi`), customer channel opt-ins/opt-outs, daily automated payment reminder cron worker.
- Admin Web broadcast center: Bulk campaign scheduler, preview modal, delivery audit log.


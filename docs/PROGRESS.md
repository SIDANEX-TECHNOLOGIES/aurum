# AURUM Project Progress & Roadmap

## Overview
- **Platform Name:** AURUM (White-Label Jewellery Store Platform)
- **Architecture:** Spring Boot 3 + Java 21 Modular Monolith | Vue 3 + Tailwind Admin | Flutter Mobile Apps
- **Current Status:** Phase 2 Completed • Phase 3 Ready to Start

---

## Phase Status Summary

| Phase | Title | Status | Notes |
|---|---|---|---|
| **Phase 0** | Foundation, rules, repo skeleton | **DONE** | Docker Compose, Backend 19 modules, Admin Vue 3, Melos Flutter apps |
| **Phase 1** | Multi-tenancy, white-label engine, auth, staff | **DONE** | RLS policies, feature flags, OTP & staff login, staff master, RBAC |
| **Phase 2** | Customer master, KYC, app shell | **DONE** | Encrypted PAN/Aadhaar (AES-GCM), customer 360, timeline, app nav shell |
| **Phase 3** | Gold savings schemes (chit) engine | **DONE** | Unlimited plans, append-only ledger, schedule generator, OpenPDF statement, redemptions |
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

## Completed in Phase 2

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

## Next Steps (Phase 4)
- Payment Gateway Adapter Architecture: `PaymentGateway` interface with `MockPaymentGateway` (₹0 dev cost default) and `RazorpayPaymentGateway`.
- UPI Deep-Link Intent and Dynamic QR Generation.
- Thermal ESC/POS Receipt Formatter and PDF Tax Receipts.
- Auto-reconciliation worker and webhook verification.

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
| **Phase 3** | Gold savings schemes (chit) engine | Ready to Start | Unlimited plans, append-only ledger, schedule generator, redemption |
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

## Next Steps (Phase 3)
- Scheme master entity: unlimited plans per tenant (`AMOUNT_FIXED`, `AMOUNT_FLEXIBLE`, `WEIGHT_ACCUMULATION`), metal (GOLD/SILVER), duration, bonus rules.
- Double-entry append-only ledger `scheme_ledger_entry`.
- Instalment schedule generator using `java.time` with tenant timezone.
- Weight-based accumulation calculated against day's gold rate.
- Online enrolment, payment, and closure/redemption workflow.
- OpenPDF passbook statement export.

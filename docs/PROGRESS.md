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
| **Phase 4** | Payments, receipts, reconciliation | **DONE** | Mock & Razorpay adapters, dynamic UPI QR, ESC/POS 58/80mm, PDF tax receipt, auto-reconciliation |
| **Phase 5** | Gold/Silver rates and Digi Gold & Silver | **DONE** | RateProvider (Mock/Manual/Api), SSE live feed, rate alerts, Digi vault, wallet ledger, SIP |
| **Phase 6** | Agent collection app, Bluetooth printing | **DONE** | Offline-first sync, Bluetooth thermal printer ESC/POS |
| **Phase 7** | Notifications (Push, WhatsApp, SMS, Bulk) | **DONE** | Multilingual templates (en/ta/hi), broadcast campaigns, daily reminder worker, in-app inbox |
| **Phase 8** | Loyalty & Referrals: tiers, points ledger, referral tree, catalog, scratch cards | In Progress | Points ledger, referral tree, reward catalog, scratch cards |
| **Phase 9** | E-commerce, catalog, dynamic pricing, cart, orders | Pending | Dynamic making-charge pricing, AR try-on, orders |
| **Phase 10** | Inventory, tags, gift stock, GST invoices | Pending | Tag print, barcode, GST split (CGST+SGST/IGST) |
| **Phase 11** | Accounts, day book, cash book, incentives | Pending | Double-entry journal, staff incentive engine, portfolio |
| **Phase 12** | Dashboards, 30+ reports, AI insights | Pending | Report library, RuleBasedInsights, forecasting |
| **Phase 13** | White-label build pipeline, release | Pending | Flavors, fastlane, CI matrix, 24/7 support module |

---

## Completed in Phase 7

1. **Database Schema & Migrations (`V8__phase7_notifications_and_campaigns.sql`)**:
   - `notification_templates`: Tenant-scoped multilingual templates (`en`, `ta`, `hi`) supporting dynamic placeholder interpolation (e.g., `{{customerName}}`, `{{amount}}`, `{{dueDate}}`), channels (`SMS`, `WHATSAPP`, `EMAIL`, `PUSH`, `IN_APP`), and trigger types (`PAYMENT_REMINDER`, `PAYMENT_RECEIPT`, `RATE_ALERT`, `SCHEME_MATURITY`, `CAMPAIGN_BROADCAST`). Pre-seeded with production-grade templates.
   - `customer_notification_preferences`: Per-customer channel opt-in/opt-out toggles (`smsEnabled`, `whatsappEnabled`, `pushEnabled`, `emailEnabled`) and preferred communication language (`en`, `ta`, `hi`).
   - `notification_campaigns`: Admin broadcast marketing & festive campaign management with target criteria, scheduled times, recipient count, and status (`DRAFT`, `SCHEDULED`, `SENDING`, `COMPLETED`, `CANCELLED`).
   - `notification_logs`: Tamper-proof append-only delivery audit trail with provider reference, delivery status (`PENDING`, `SENT`, `DELIVERED`, `FAILED`, `SUPPRESSED_OPT_OUT`), read status (`isRead`), and failure diagnostics.
   - DB trigger `prevent_notification_logs_modification()` protecting delivery logs from updates or deletions.
   - PostgreSQL Row-Level Security (RLS) policies on all tables.

2. **Adapter Architecture (Zero Dev Cost)**:
   - `SmsSender` (`MockSmsSender`): ₹0 cost SMS gateway with simulation logging.
   - `WhatsAppSender` (`MockWhatsAppSender`): ₹0 cost Meta WhatsApp Cloud API adapter with template formatting.
   - `EmailSender` (`MockEmailSender`): ₹0 cost SMTP/Transactional email adapter.
   - `PushSender` (`MockPushSender`): ₹0 cost FCM/APNs push notification adapter.

3. **Notification Services & Automated Cron Reminders**:
   - `NotificationService`:
     - Template rendering engine with dynamic variable substitution and multilingual language fallback (`ta` / `hi` -> `en`).
     - Customer preference opt-out suppression to respect Do-Not-Disturb preferences.
     - Automated `@Scheduled` daily payment reminder engine evaluating active chit instalments due within 3 days.
     - Broadcast campaign executor processing bulk customer deliveries.
     - Customer in-app notification inbox (`/inbox`, mark as read).

4. **REST API & Endpoints (`NotificationController`)**:
   - Multilingual Templates: `GET /templates`, `POST /templates`, `PUT /templates/{id}`.
   - Preferences: `GET /preferences/{customerId}`, `PUT /preferences/{customerId}`.
   - Broadcast Campaigns: `GET /campaigns`, `POST /campaigns`, `POST /campaigns/{id}/send`.
   - In-app Inbox: `GET /inbox`, `POST /inbox/{id}/read`.
   - Delivery Logs & Audit: `GET /logs`.

5. **Admin Web Broadcast Center**:
   - `NotificationsView.vue`: KPI metric cards (Total Broadcasts, In-App Delivered, WhatsApp Sent, SMS Dispatches), Broadcast Campaigns table, Multilingual Templates Catalog with language badges (`EN`, `TA`, `HI`), Delivery Audit Log with provider refs, and "+ New Broadcast Campaign" modal with real-time preview.
   - Integrated into `router/index.js` (`/notifications`) and `AppLayout.vue` sidebar navigation with `BellRing` icon.

6. **Customer Mobile App**:
   - Notifications Inbox modal with unread indicators, channel icon tags, and timestamps.
   - Notification Preferences bottom sheet in Account settings with SMS, WhatsApp, Push, Email toggles, and preferred language selector (`English`, `தமிழ்`, `हिंदी`).

7. **Quality & Test Gates**:
   - `NotificationIntegrationTest`: Validates multilingual template rendering, preference suppression, fallback behavior, broadcast campaigns, and automated scheduled chit reminder jobs.
   - **50 / 50 backend tests passing (100% success rate)**.
   - `npm run build` passing cleanly in 1.2s.
   - `flutter analyze` passing with **0 warnings and 0 errors**.

---

## Next Steps (Phase 8: Loyalty & Referrals Engine)
- Database schema (`V9__phase8_loyalty_and_referrals.sql`):
  - `loyalty_tiers`: Bronze, Silver, Gold, Platinum tiers with minimum spends and points accrual multipliers.
  - `points_ledger`: Append-only immutable points ledger with trigger `prevent_points_ledger_modification()`.
  - `referral_tree`: Multi-level referral relationships with referral codes and bonus points credit.
  - `reward_catalog`: Redeemable gifts and vouchers with points costs.
  - `scratch_cards`: Gamified digital scratch cards issued on timely instalment payments.
- Backend Services: `LoyaltyService`, `ReferralService`, `ScratchCardService`, `LoyaltyController`.
- Admin Web: `LoyaltyView.vue` for tier configurations, reward catalog management, and referral tree exploration.
- Customer Mobile App: Loyalty card, points balance, digital scratch card scratching interaction, and reward redemption.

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


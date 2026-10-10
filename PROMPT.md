# AURUM — White-Label Jewellery Store Platform
### Phase-by-Phase IDE Prompt Pack (Cursor / Windsurf / Antigravity / Claude Code)

> **AURUM is a working name.** Replace it everywhere (`{{PLATFORM_NAME}}`) with your own brand (e.g. a Sidanex product name).
> Each shop that buys it gets **its own name, logo, colours, features, and app-store build** from the same codebase.

---

## 0. How to use this file

1. Create an empty repo. Put this README at the root.
2. Run **Phase 0 first** and commit. Phase 0 creates the rules file (`AGENTS.md` / `.cursorrules`) that every later phase depends on.
3. Paste **one phase prompt at a time** into the IDE. Do not move to the next phase until the phase's **Acceptance checklist** passes.
4. After each phase, tell the IDE: *"Update `docs/PROGRESS.md` with what is done, what is stubbed, and what is next."* This keeps context alive across sessions.
5. Every prompt names the **tech stack per requirement**. The IDE must not swap libraries without asking.

---

## 1. Honest answer on "free of cost"

| Area | During development | In production |
|---|---|---|
| Code, frameworks, DB, Redis, Docker, CI | Free (all open source / free tiers) | Free if self-hosted; small VPS cost otherwise |
| Payment gateway (UPI, cards, net banking, wallets, international) | Free in **sandbox / test mode** | Per-transaction fees (set by gateway) |
| SMS | Mocked (logs to console) | Paid per SMS (DLT registration needed in India) |
| WhatsApp alerts | Meta Cloud API test number is free | Per-conversation charges after free tier |
| Email | Free SMTP tiers (Brevo / Gmail SMTP for dev) | Free tier limits, then paid |
| Push notifications | Firebase Cloud Messaging is free | Free |
| Gold & Silver rates | Manual rate entry by jeweller (free) + free API tier as optional source | Paid API if high volume |
| Digi Gold & Silver | **Mock provider** (simulated ledger) | Needs a licensed partner (MMTC-PAMP, Augmont, SafeGold, etc.) and their commercial terms |
| Virtual try-on | Free (ML Kit / MediaPipe, on-device) | Free |
| AI insights | Free (rule-based + local Ollama) | Free if self-hosted |
| App stores | — | Google Play one-time fee, Apple yearly fee |
| Logistics (courier tracking) | Mock + manual AWB entry | Courier aggregator API (Shiprocket, Delhivery, etc.) charges |

**Strategy:** every paid external service sits behind an **adapter interface** with a **mock/sandbox implementation**. Development costs ₹0. For each client you plug in the real provider by configuration, not by rewriting code.

> **Regulatory note (verify with a CA / lawyer before going live):** gold savings schemes, digital gold, GST on jewellery, KYC/PAN rules for large transactions, and BIS hallmarking all have rules that change. The prompts below make rates, tax percentages, limits and disclaimers **configurable**, never hard-coded.

---

## 2. Final architecture and tech stack (locked)

| Layer | Choice | Why |
|---|---|---|
| Customer mobile app (Android + iOS) | **Flutter 3.x**, Riverpod, go_router, Dio, Drift (SQLite offline cache), freezed | One codebase, flavors for white-label |
| Staff / Agent mobile app | **Flutter** (separate app, shared `packages/core_ui`, `packages/api_client`) | Collection, billing, Bluetooth printing |
| Admin / Back-office web | **Vue 3 + Vite + Pinia + TailwindCSS** | Matches your existing Sidanex stack |
| Backend API | **Java 21 + Spring Boot 3**, Spring Security (JWT + refresh), Spring Data JPA, Flyway, MapStruct, OpenAPI (springdoc) | Matches your existing stack |
| Database | **PostgreSQL 16** with **Row-Level Security** for tenant isolation | Free, strong multi-tenancy |
| Cache / queue / scheduler lock | **Redis** + Spring `@Scheduled` + ShedLock | Free |
| File storage | **MinIO** (S3-compatible, self-hosted) | Free; swap to S3/R2 later |
| PDF / Excel | **OpenPDF** (invoices, receipts, ledgers) + **Apache POI** (Excel exports) | Free |
| Barcode / QR | **ZXing** (backend), `barcode_widget` (Flutter) | Free |
| Push | **Firebase Cloud Messaging** | Free |
| Charts | **fl_chart** (Flutter), **Apache ECharts** (Vue) | Free |
| Bluetooth printing | `print_bluetooth_thermal` + `esc_pos_utils_plus` | 58 mm / 80 mm ESC-POS receipt printers |
| Virtual try-on | **Google ML Kit Face Mesh** (earrings, necklace) + **MediaPipe Hands** (rings, bangles) | On-device, free |
| AI insights | Rule engine + optional **Ollama** (local LLM) behind an `InsightsProvider` interface | No paid API needed |
| Observability | Spring Actuator, Micrometer, Grafana + Loki (optional), Sentry free tier | Free |
| CI/CD | **GitHub Actions** + Fastlane | Free for private repos within limits |
| Deployment | Docker Compose (dev), Kubernetes/Docker on VPS or your Cloudflare Tunnel setup (prod) | Matches your infra |

### Repository layout

```
aurum/
├── AGENTS.md                      # rules for the IDE (created in Phase 0)
├── README.md                      # this file
├── docs/                          # PROGRESS.md, ARCHITECTURE.md, ADRs, API.md
├── backend/                       # Spring Boot modular monolith
├── admin-web/                     # Vue 3 back-office
├── mobile/
│   ├── packages/
│   │   ├── core_ui/               # design system, theming from tenant config
│   │   ├── api_client/            # generated from OpenAPI
│   │   └── core_domain/           # shared models
│   ├── customer_app/              # Flutter, flavors per tenant
│   └── staff_app/                 # Flutter, agents + counter staff
├── infra/                         # docker-compose, k8s, nginx, minio, grafana
└── tools/                         # tenant onboarding + white-label build scripts
```

### Backend modules (modular monolith, one package each)

`tenant`, `auth`, `staff`, `customer`, `scheme` (chit), `payment`, `rates`, `digigold`, `catalog`, `order`, `inventory`, `invoice`, `accounts`, `loyalty`, `notification`, `report`, `insights`, `support`, `audit`.

---

## 3. Feature coverage map (every line from the brochure)

| # | Feature | Phase |
|---|---|---|
| 1 | Unlimited gold savings schemes (multiple plans) | 3 |
| 2 | Digi Gold & Silver investments | 5 |
| 3 | Daily gold & silver rate updates / rate alerts | 5 |
| 4 | Integrated e-commerce store with digital catalogue | 8 |
| 5 | Up to 200 product listing (configurable limit per plan) | 8 |
| 6 | Agent collection app | 6 |
| 7 | 30+ reports | 11 |
| 8 | Order & delivery tracking | 8 |
| 9 | Virtual jewellery try-on | 8 |
| 10 | Multiple payment options (UPI, cards, net banking, wallets, international) | 4 |
| 11 | Automated payment reminders & overdue alerts | 7 |
| 12 | Online scheme redemption from the app | 3 |
| 13 | Customer portfolio management | 10 |
| 14 | Purchase plan management | 10 |
| 15 | Mobile collection for Digi Gold | 6 |
| 16 | Bluetooth print support for receipts | 6 |
| 17 | Push notifications (offers, promotions, updates, special-day wishes) | 7 |
| 18 | WhatsApp alerts (payments, reminders, promotions) | 7 |
| 19 | Low stock alerts | 9 |
| 20 | Customer dashboard (real-time savings tracking and history) | 11 |
| 21 | Jeweller's dashboard (AI-powered insights and growth suggestions) | 11 |
| 22 | Day book, cash book, ledger management | 10 |
| 23 | Payment gateway integration | 4 |
| 24 | Savings scheme master | 3 |
| 25 | Chit ledger report | 3 / 11 |
| 26 | Chit close management | 3 |
| 27 | Chit pending follow-up SMS | 7 |
| 28 | Bulk SMS & email integration | 7 |
| 29 | 24/7 support | 12 |
| 30 | Gift inventory management & gift issue receipts | 9 |
| 31 | Staff master (records and roles) | 1 |
| 32 | Incentive master (staff incentive tracking) | 10 |
| 33 | Role-based login with access control | 1 |
| 34 | Tag print for jewellery labelling | 9 |
| 35 | Invoicing with GST compliance | 9 |
| 36 | EMI / instalment options for purchases | 8 |
| 37 | Data analytics & financial reports | 11 |
| 38 | Loyalty points & rewards system | 8 |
| 39 | Logistics integration for delivery & tracking | 8 |
| 40 | Instant receipts & transaction records | 4 |
| 41 | Very easy, intuitive interface (all age groups) | All (UX rules in Phase 0) |
| 42 | Android & iOS support | 2 / 12 |
| 43 | Fully branded with the jeweller's own store name & logo | 1 / 12 |

---

# PHASE 0 — Foundation, rules, and repo skeleton

**Goal:** a running skeleton and a rules file that keeps the IDE consistent for the entire project.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Monorepo scaffolding | Git, folders as above |
| Backend skeleton | Spring Boot 3, Java 21, Gradle (Kotlin DSL) or Maven, Flyway, springdoc-openapi |
| Local infra | Docker Compose: PostgreSQL 16, Redis, MinIO, MailHog (dev email), Adminer |
| Admin skeleton | Vue 3 + Vite + Pinia + Tailwind + Vue Router + vue-i18n |
| Mobile skeleton | Flutter, melos workspace, Riverpod, go_router |
| Code quality | Spotless/Checkstyle, ESLint + Prettier, `flutter analyze`, pre-commit hooks |

**Prompt**

```text
You are a senior full-stack architect. Create the foundation of a multi-tenant, white-label
jewellery store platform called {{PLATFORM_NAME}}. Do NOT build business features yet.

1. Create the monorepo layout: backend/, admin-web/, mobile/{packages/{core_ui,api_client,core_domain},
   customer_app,staff_app}, infra/, tools/, docs/.
2. Backend: Spring Boot 3 + Java 21 modular monolith. One top-level package per module:
   tenant, auth, staff, customer, scheme, payment, rates, digigold, catalog, order, inventory,
   invoice, accounts, loyalty, notification, report, insights, support, audit. Each module has
   api/, domain/, service/, repo/, and a package-info.java stating its public surface.
   Add Flyway, springdoc-openapi, Actuator, a global exception handler returning RFC 7807 problem JSON,
   and a standard ApiResponse/pagination envelope.
3. infra/docker-compose.yml with PostgreSQL 16, Redis, MinIO, MailHog, Adminer. One command
   (`make up`) starts everything. Provide a Makefile and .env.example.
4. admin-web: Vue 3 + Vite + Pinia + Tailwind + vue-i18n, with a layout shell (sidebar, topbar, breadcrumbs),
   dark/light theme driven by CSS variables (so tenant branding can override them later).
5. mobile: a melos workspace with the two Flutter apps and three shared packages. Theming must read
   from a TenantTheme object (colors, logo, fonts) — never hard-code brand colors.
6. Create AGENTS.md (also copy to .cursorrules) containing these NON-NEGOTIABLE rules:
   - Every table has tenant_id; all queries are tenant-scoped (Postgres Row-Level Security + a
     TenantContext resolved from the JWT). Never trust a tenant_id sent by the client.
   - Money is stored as BIGINT paise (never float). Gold/silver weight is stored as NUMERIC(12,3) grams.
   - Every external service (payment, SMS, WhatsApp, email, rates, digi-gold, logistics, AI) is behind
     an interface with a MOCK implementation selected by config. No vendor SDK is called outside its adapter.
   - Every feature is gated by a per-tenant feature flag (see tenant module, Phase 1).
   - Every user-facing string goes through i18n (English + Tamil + Hindi to start).
   - UX rules: large tap targets (min 48dp), minimum 16sp body text, high contrast, max 3 taps to
     pay or view balance, icons always paired with labels, no jargon. Must be usable by elderly users.
   - Audit log for every create/update/delete on money-related entities.
   - Every phase ends with unit tests + one integration test (Testcontainers) + updated docs/PROGRESS.md.
   - Do not add a paid dependency or paid API without asking me.
7. Write docs/ARCHITECTURE.md (diagram in Mermaid) and docs/PROGRESS.md.
8. Set up GitHub Actions: backend test, admin-web lint+build, flutter analyze+test.

Deliver: everything compiles, `make up` works, /actuator/health returns UP, admin-web shows the shell,
both Flutter apps launch to a themed splash screen.
```

**Acceptance checklist**
- [ ] `make up` starts all containers
- [ ] Backend, admin-web, and both Flutter apps run
- [ ] `AGENTS.md` exists and the IDE quotes it when asked
- [ ] CI is green

---

# PHASE 1 — Multi-tenancy, white-label engine, auth, staff & roles

**Goal:** one deployment serves many jewellery shops; each has its own branding, feature set, users, and permissions.

**Covers:** #31 Staff master, #33 Role-based login, #43 Fully branded, plus the white-label foundation.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Tenant isolation | PostgreSQL RLS (`SET app.tenant_id` per request/transaction), Hibernate filter as a second guard |
| Authentication | Spring Security, JWT access (15 min) + rotating refresh token (Redis), BCrypt/Argon2 |
| Customer login | Mobile number + OTP (OTP provider behind `OtpSender` interface, MOCK prints OTP to log) |
| Staff login | Username/mobile + password, optional OTP 2FA |
| Roles & permissions | Permission-based RBAC (`customer.read`, `scheme.create`, ...), roles are bundles of permissions per tenant |
| Branding config | `tenant_branding` table + public `GET /public/tenant-config` endpoint (name, logo URL, colours, fonts, support number) |
| Feature flags | `tenant_feature` table (key, enabled, limits) cached in Redis |
| Logo/asset upload | MinIO presigned URLs |
| Staff master UI | Vue 3 + Pinia + Tailwind data tables (TanStack Table) |

**Prompt**

```text
Implement Phase 1 on top of the existing repo. Follow AGENTS.md strictly.

BACKEND
1. tenant module: tables tenant, tenant_branding (display_name, logo_url, icon_url, primary_color,
   secondary_color, accent_color, font_family, splash_url, support_phone, support_email, whatsapp_number,
   currency, timezone, default_language), tenant_feature (feature_key, enabled, limit_value),
   tenant_domain (custom domain mapping). Seed a "demo-jewellers" tenant.
2. Feature keys to define as an enum: GOLD_SCHEMES, DIGI_GOLD, DIGI_SILVER, RATE_ALERTS, ECOMMERCE,
   VIRTUAL_TRYON, AGENT_COLLECTION, BLUETOOTH_PRINT, WHATSAPP, SMS, EMAIL, PUSH, EMI, LOYALTY, GIFT_INVENTORY,
   INCENTIVES, TAG_PRINT, GST_INVOICING, AI_INSIGHTS, BULK_MESSAGING, PRODUCT_LIMIT (limit_value=200).
   Provide @RequiresFeature annotation and a FeatureService.isEnabled(tenant, key).
3. Tenant resolution: from JWT claim for authenticated calls; from X-Tenant-Code header or domain for
   public calls (login, tenant-config). Implement RLS policies via Flyway for every tenant-scoped table
   and a reusable helper to apply RLS to new tables.
4. auth module: customer OTP login (mock sender), staff password login, refresh rotation, logout,
   device registration (fcm_token, device_id, platform), rate limiting on OTP, account lockout.
5. staff module (Staff master): staff profile (code, name, phone, email, designation, branch, joining date,
   photo, status), roles, permissions. Roles seeded: OWNER, ADMIN, MANAGER, CASHIER, SALES, AGENT,
   ACCOUNTANT, SUPPORT. Permissions are fine-grained and editable per tenant via API.
6. Branch master (a tenant can have multiple branches) and attach staff to branches.
7. Audit module: append-only audit_log written via an aspect for sensitive entities.
8. Super-admin (platform owner) API to create a tenant, set branding, toggle features, create the first OWNER.

ADMIN-WEB
9. Login page (staff), tenant switcher for platform super-admin, Branding Settings screen with live
   preview (name, logo upload, colour pickers, font), Feature Toggles screen (super-admin only),
   Staff Master list/create/edit, Roles & Permissions matrix editor, Branch master.
10. The whole admin UI must re-theme from tenant branding at login (CSS variables).

MOBILE
11. In customer_app and staff_app: on launch call /public/tenant-config, build TenantTheme, show the
    jeweller's logo + name on splash and login. Implement OTP login (customer) and password login (staff),
    secure token storage (flutter_secure_storage), auto refresh, and hide screens whose feature flag is off.

TESTS: RLS isolation test proving tenant A can never read tenant B data (Testcontainers). Permission tests.

Update docs/PROGRESS.md and docs/API.md.
```

**Acceptance checklist**
- [ ] Two tenants with different logos/colours show different branded apps from the same build
- [ ] A cashier cannot open an owner-only screen (UI hidden **and** API returns 403)
- [ ] RLS test passes

---

# PHASE 2 — Customer master, KYC, and app shell

**Goal:** register customers (self-service in the app, or by staff at the counter) with KYC.

**Covers:** #42 (Android/iOS shell), #41 (easy UI), foundation for #13.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Customer CRUD + search | Spring Data JPA + Postgres `pg_trgm` for fuzzy name/phone search |
| KYC documents | MinIO storage, PAN/Aadhaar number stored **encrypted** (AES-GCM, key from env), only last 4 digits shown |
| Image capture | Flutter `image_picker`, `image_cropper`, `flutter_image_compress` |
| Special days (birthday/anniversary) | Stored on the customer profile for Phase 7 wishes |
| Referral | Referral code per customer |
| Offline cache | Drift (SQLite) |
| Localization | Flutter `intl` + ARB files, vue-i18n |

**Prompt**

```text
Implement Phase 2. Follow AGENTS.md.

BACKEND (customer module)
1. Customer: code, name, mobile (unique per tenant), email, DOB, anniversary, gender (optional), address,
   city, pincode, nominee, preferred language, referral_code, referred_by, branch, status, created_by.
2. KYC: PAN, Aadhaar (store encrypted; expose masked), photo, address proof upload to MinIO via presigned URL.
   KYC status: PENDING / VERIFIED / REJECTED with reviewer + timestamp. Make KYC thresholds configurable
   per tenant (e.g., PAN required for a scheme total above a configured amount).
3. Search API: by name, mobile, customer code, with fuzzy matching and pagination.
4. Customer merge/duplicate detection by mobile.
5. Customer timeline: a read model that later phases append events to (payment, scheme joined, order, etc.).

ADMIN-WEB: Customer list with filters, create/edit form, KYC review screen with document viewer and
approve/reject, customer 360 page (tabs reserved for Schemes, Digi Gold, Orders, Payments, Loyalty).

CUSTOMER APP: onboarding (language pick -> mobile OTP -> profile -> optional KYC upload), bottom navigation
shell: Home, Schemes, Shop, Wallet (Digi), Profile. Large-text accessibility mode toggle in Profile.
Tabs for features whose flag is off are hidden.

STAFF APP: customer search + quick-create at the counter, KYC capture via camera.

TESTS: encryption round-trip, masking, tenant isolation, search relevance.
```

**Acceptance checklist**
- [ ] Customer can self-register in the app and staff can approve KYC in admin
- [ ] Aadhaar/PAN never appear unmasked in API responses or logs

---

# PHASE 3 — Gold savings schemes (chit) engine

**Goal:** the heart of the product. Unlimited scheme plans, enrolment, instalments, ledger, closing, redemption.

**Covers:** #1 Unlimited schemes, #24 Scheme master, #25 Chit ledger (data), #26 Chit close management, #12 Online redemption.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Scheme master | JPA entities with a flexible `scheme_plan` model (see prompt) |
| Instalment schedule | Generated on enrolment; Java `java.time`, tenant timezone |
| Ledger | **Double-entry style** `scheme_ledger_entry` table (append-only), balance derived, never edited |
| Weight-based schemes | Gold weight accumulated at the **rate of the day** (uses Phase 5 rates; mock rates until then) |
| Close/maturity jobs | Spring `@Scheduled` + ShedLock |
| Redemption workflow | State machine (Spring StateMachine or a hand-written enum transition table) |
| PDF statement | OpenPDF |
| Mobile UI | Flutter: scheme cards, progress ring (`percent_indicator`), history list |

**Prompt**

```text
Implement Phase 3 (scheme module). Follow AGENTS.md. Money in paise, weight in grams NUMERIC(12,3).

1. SCHEME MASTER (unlimited plans per tenant). Fields: name, code, type (AMOUNT_FIXED, AMOUNT_FLEXIBLE,
   WEIGHT_ACCUMULATION), metal (GOLD/SILVER), duration_months, instalment_amount (or min/max), due_day rule
   (fixed day, or anniversary of join date), grace_days, late_fee rule, bonus rule (e.g., jeweller pays the
   last instalment / x% bonus / making-charge waiver), maturity benefit type (VOUCHER, GOLD_WEIGHT,
   DISCOUNT_ON_MAKING), min/max enrolments, joining window (start/end), terms_and_conditions text,
   active flag, branch applicability. Make it fully data-driven so a new scheme needs zero code.
2. ENROLMENT: customer joins a plan (from app or by staff). Generate the instalment schedule. Unique
   chit/account number per tenant with configurable prefix and format. Support nominee, joining fee, and
   transfer between customers/branches (audit-logged).
3. LEDGER: append-only scheme_ledger_entry (enrolment, instalment_due, payment, late_fee, bonus,
   adjustment, closure, redemption). Running balance is computed. No update/delete endpoints exist.
   For weight schemes, each payment records the rate used and grams credited.
4. CHIT LEDGER REPORT (backend data + PDF + Excel): per chit — all dues, payments, pending, bonus, balance.
5. CHIT CLOSE MANAGEMENT: states ACTIVE -> MATURED -> REDEEMED, plus PREMATURE_CLOSURE and DEFAULTED.
   Rules per plan (e.g., premature closure penalty, refund policy). Maturity detection job runs daily.
   Closing produces a Redemption Voucher (PDF with QR) and a ledger closure entry.
6. ONLINE REDEMPTION (customer app): customer taps "Redeem" when matured -> chooses voucher or store
   pickup/delivery -> request goes to staff approval queue -> approved -> voucher code generated and
   shown in app + sent by notification. Staff can validate and consume the voucher at the counter
   (staff app QR scan).
7. Overdue engine: nightly job marks overdue instalments, computes late fees, emits domain events
   (InstalmentDue, InstalmentOverdue, SchemeMatured) consumed later by notifications (Phase 7).
8. Admin-web: Scheme Master CRUD with a live "preview schedule" panel, Enrolments list, Chit detail page
   with ledger, Close/Redeem queue with approve/reject, Chit Ledger report with export.
9. Customer app: Schemes tab (my schemes, progress ring, next due, history), Join Scheme flow with T&C
   acceptance, scheme detail, Redeem flow, statement download.

TESTS: schedule generation for every scheme type, late-fee math, ledger balance invariants, state machine,
redemption authorization, idempotent nightly job.
```

**Acceptance checklist**
- [ ] Create a 11-month plan and a weight-based plan **without writing code**
- [ ] Ledger is append-only (no edit endpoints, DB trigger blocks UPDATE/DELETE)
- [ ] Voucher scan works end to end

---

# PHASE 4 — Payments, receipts, and reconciliation

**Goal:** collect money online and offline, give instant receipts, keep a trustworthy transaction record.

**Covers:** #10 Multiple payment options, #23 Payment gateway integration, #40 Instant receipts & transaction records.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Gateway abstraction | `PaymentGateway` interface; adapters: **Razorpay** (UPI, cards, net banking, wallets, international — test mode free), **Cashfree / PayU** as alternates, **MockGateway** for offline dev |
| Mobile checkout | Razorpay Flutter SDK (`razorpay_flutter`), UPI intent fallback |
| Webhook handling | Signature verification, idempotency key table, retry-safe processing |
| Offline payments | Cash, cheque, bank transfer, card-at-counter, recorded by staff with reference |
| Receipts | OpenPDF receipt generator + QR with verification URL; share via Flutter `share_plus` |
| Reconciliation | Daily job comparing gateway settlement report to the ledger |
| Refunds | Gateway refund API through the adapter |

**Prompt**

```text
Implement Phase 4 (payment module). Follow AGENTS.md. Never store card data. Never log secrets.

1. PaymentGateway interface: createOrder, verifySignature, fetchPayment, refund, parseWebhook.
   Implement RazorpayGateway (test keys from per-tenant encrypted config) and MockGateway. Gateway
   credentials are stored per tenant (encrypted) so every jeweller can use their own merchant account.
   Support enabling methods per tenant: UPI, CARD, NETBANKING, WALLET, INTERNATIONAL, CASH, CHEQUE, BANK_TRANSFER.
2. Payment entity: purpose (SCHEME_INSTALMENT, DIGI_GOLD_BUY, ORDER, EMI, INVOICE, OTHER), purpose_ref_id,
   amount_paise, status (CREATED, PENDING, SUCCESS, FAILED, REFUNDED, PARTIALLY_REFUNDED), method,
   gateway_ref, collected_by (staff/agent/self), branch, device info, idempotency_key.
3. Webhook endpoint with signature verification and an idempotent processor. A successful payment must
   atomically: mark payment SUCCESS, post the ledger entry in the owning module (via a domain event),
   create a receipt, and append the customer timeline. Use the transactional outbox pattern.
4. Staff-recorded payments: cash/cheque/bank/UPI-QR at the counter or by an agent, with mandatory
   reference for non-cash, optional photo of cheque/slip, and a configurable cash limit warning.
5. RECEIPT: sequential receipt number per tenant+branch+financial-year, PDF with the tenant's logo and
   details, QR to a public verification page, shareable via WhatsApp/Share sheet. Thermal-printer-ready
   text layout generated server-side (58mm/80mm) for Phase 6.
6. Refunds and failed-payment retry flow. Reconciliation job and an admin screen listing mismatches.
7. Customer app: Pay Now sheet (choose method), saved UPI/card handled by gateway only, payment status
   screen, receipts list with download/share, transaction history with filters.
8. Admin-web: Payments list, payment detail with gateway payload viewer (secrets redacted), refund
   action with permission check, reconciliation screen, gateway settings per tenant.

TESTS: webhook replay, duplicate webhook, tampered signature, race between app callback and webhook,
refund math, receipt numbering under concurrency.
```

**Acceptance checklist**
- [ ] Pay a scheme instalment with a test UPI/card payment; ledger and receipt appear instantly
- [ ] Sending the same webhook twice changes nothing

---

# PHASE 5 — Gold/Silver rates and Digi Gold & Silver

**Goal:** live-ish rates, rate alerts, and buying/selling digital gold & silver.

**Covers:** #2 Digi Gold & Silver, #3 Daily rate updates / rate alerts.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Rate sources | `RateProvider` interface: **ManualRateProvider** (jeweller enters rates, free, how most shops operate), **ApiRateProvider** (a free-tier metals API), **MockRateProvider** |
| Rate storage | `metal_rate` time-series table (metal, purity 24K/22K/18K/999, buy, sell, source, effective_at) |
| Live updates | Server-Sent Events / WebSocket (Spring) to apps; Redis cache for latest rate |
| Rate history charts | fl_chart (mobile), ECharts (admin) |
| Alerts | `rate_alert` table (target price, direction, channel) evaluated by a scheduled job |
| Digi Gold | `DigiGoldProvider` interface; **MockDigiGoldProvider** (simulated vault + ledger) now; adapters for MMTC-PAMP/Augmont/SafeGold later when the client has a contract |
| Wallet ledger | Grams-based append-only ledger, separate from rupee ledger |
| Auto-invest | Recurring SIP (daily/weekly/monthly) via scheduler + payment mandate abstraction |

**Prompt**

```text
Implement Phase 5 (rates + digigold modules). Follow AGENTS.md.

RATES
1. RateProvider interface and three implementations (Manual, Api, Mock). Per-tenant config picks the provider
   and optional markup/spread (e.g., sell = base + x per gram) because shops publish their own rates.
2. Admin-web "Today's Rates" screen: staff enter 24K/22K/18K gold and silver rate per gram, save with
   effective time, history table, undo-last-entry with audit. Rate change publishes an event + SSE message.
3. Public + authenticated endpoints for current rate and history (1D, 1W, 1M, 1Y).
4. Rate alerts: customer sets "notify me when 22K <= X" or ">= X". Scheduled evaluator, one-shot or repeating,
   emits AlertTriggered events for Phase 7. Daily rate broadcast event at a configurable time.
5. Customer app: Home rate ticker, rate chart screen, alert management screen.

DIGI GOLD / SILVER
6. DigiGoldProvider interface: getQuote(metal, amount|grams), buy, sell, getHoldings, createDeliveryRequest.
   Implement MockDigiGoldProvider with a simulated vault. All provider calls are idempotent and logged.
7. Wallet: customer_metal_wallet (metal, grams) with append-only wallet_ledger. Buy flow: lock quote for a
   configurable 2-minute window -> take payment through Phase 4 -> on success credit grams. Sell flow: grams
   -> rupee credit to bank/UPI payout request (staff-approval queue configurable). Gift/transfer between
   customers optional behind a flag.
8. SIP: recurring buys (daily/weekly/monthly) with pause/resume/cancel.
9. Show regulatory disclaimer text (configurable per tenant) on every buy screen and require acceptance once.
10. Customer app Wallet tab: holdings in grams and current value, buy/sell, SIP, transaction history,
    profit/loss vs average buy rate. Admin-web: Digi holdings report, payout queue, provider settings.

TESTS: gram-rounding rules, quote expiry, double-submit protection, ledger vs holdings invariants.
```

**Acceptance checklist**
- [ ] Changing the rate in admin updates the customer app within seconds
- [ ] Buy → holdings → sell works end to end using the mock provider

---

# PHASE 6 — Agent collection app, mobile Digi collection, Bluetooth printing

**Goal:** field agents collect instalments door to door and print receipts on the spot.

**Covers:** #6 Agent collection app, #15 Mobile collection for Digi Gold, #16 Bluetooth print support.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Agent app | Flutter `staff_app` with agent role module |
| Offline-first collection | Drift (SQLite) outbox queue + `connectivity_plus` + background sync (`workmanager`) |
| Route / area assignment | Agent-to-customer assignment tables; optional `geolocator` check-in |
| Bluetooth printer | `print_bluetooth_thermal`, `esc_pos_utils_plus` (58/80 mm ESC-POS) |
| Collection UPI QR | Dynamic UPI QR generated with `qr_flutter` for customer to scan and pay |
| Daily agent settlement | Agent cash-in-hand ledger and handover approval |

**Prompt**

```text
Implement Phase 6 in staff_app + backend. Follow AGENTS.md.

BACKEND
1. Agent module: agent profile (extends staff), commission rule reference (Phase 10), assigned customers/areas,
   collection targets, daily route list. API: GET /agent/today (assigned dues sorted by area), POST /agent/collections
   (supports a batch sync with client-generated idempotency keys).
2. Collection types: scheme instalment (cash/UPI QR/cheque) and Digi Gold top-up (buy grams at the locked rate
   of that moment). Reuse Phase 3/4/5 services; do NOT duplicate logic.
3. Agent cash ledger: collected cash accumulates as "cash in hand"; end-of-day handover entry requires cashier
   approval. Admin-web screen for handover approval and variance report.
4. Geo/time stamp on each collection (optional by flag), and a "collection visit" log (visited, not available,
   promise-to-pay date).

STAFF APP (AGENT MODE)
5. Today screen: list of due customers with amount, overdue days, phone call + WhatsApp buttons, search.
6. Collect screen: choose scheme or Digi Gold, amount (prefilled), method (cash / UPI QR / cheque), confirm.
   UPI QR generated on-screen; payment confirmation arrives via webhook/poll.
7. Offline-first: collections saved to a local outbox, receipt generated locally with a temporary number,
   synced when online; show sync status; conflict handling when the server rejects a duplicate.
8. BLUETOOTH PRINTING: printer pairing screen, remembered default printer, receipt template (shop name, address,
   GSTIN if enabled, receipt no, date, customer, chit no, amount, balance, rate used for Digi, agent name,
   footer text), 58mm and 80mm layouts, test print, reprint, graceful errors for permission/printer-off.
   Handle Android 12+ Bluetooth permissions and iOS limitations (note: iOS supports BLE printers only; document it).
9. End-of-day summary screen: totals by method, handover submission.

TESTS: outbox idempotency, offline->online sync, receipt layout snapshot tests, permission flows.
```

**Acceptance checklist**
- [ ] Collect cash in airplane mode, print a receipt, come online, and it syncs once
- [ ] Handover approval closes the day

---

# PHASE 7 — Notifications: push, WhatsApp, SMS, email, reminders, bulk

**Goal:** one notification engine that every module publishes events into.

**Covers:** #11 Automated reminders & overdue alerts, #17 Push notifications, #18 WhatsApp alerts, #27 Chit pending follow-up SMS, #28 Bulk SMS & email.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Event bus | Spring `ApplicationEventPublisher` + transactional outbox table + Redis stream for async fan-out |
| Templates | Template table with variables (`{{customer_name}}`, `{{amount}}`), versioned, per language |
| Push | Firebase Admin SDK (FCM) |
| WhatsApp | `WhatsAppSender` interface: **Meta WhatsApp Cloud API** adapter (free test number), Mock adapter |
| SMS | `SmsSender` interface: adapters for **MSG91 / Fast2SMS / Twilio** (pick one for the client), Mock adapter; DLT template-id field on every template (India) |
| Email | `EmailSender` interface: SMTP adapter (Brevo free tier / Gmail SMTP for dev), MailHog in dev |
| Scheduling | `@Scheduled` + ShedLock; per-tenant send windows (no messages at night) |
| Bulk campaigns | Segment query builder + batch sender with rate limiting (Bucket4j) and delivery status webhooks |

**Prompt**

```text
Implement Phase 7 (notification module). Follow AGENTS.md. All senders have a MOCK that logs to console.

1. Notification core: Notification(event_type, channel, recipient, template_id, payload, status, provider_ref,
   attempts, scheduled_at). Retry with exponential backoff, dead-letter list, per-channel delivery status,
   user preference (opt-out per channel), tenant quiet hours.
2. Template manager: per tenant, per event, per channel, per language, with variables and preview. Seed
   defaults for: PAYMENT_SUCCESS, INSTALMENT_DUE_SOON (3 days / 1 day / today), INSTALMENT_OVERDUE (day 1, 3, 7),
   SCHEME_MATURED, REDEMPTION_APPROVED, RATE_ALERT, DAILY_RATE, ORDER_PLACED/SHIPPED/DELIVERED, LOW_STOCK (staff),
   BIRTHDAY, ANNIVERSARY, FESTIVAL_OFFER, KYC_STATUS, OTP.
3. Reminder rules engine (admin-configurable): "N days before due", "on due date", "every M days when overdue,
   max K times" per scheme, per channel, with escalation (push -> WhatsApp -> SMS).
4. CHIT PENDING FOLLOW-UP SMS: a screen listing all customers with pending instalments (filters: scheme,
   overdue days, branch, agent) with select-all and "Send follow-up SMS/WhatsApp" using a chosen template;
   log every follow-up attempt on the customer timeline.
5. Special-day wishes: daily job for birthdays/anniversaries/festivals calendar (tenant-editable) sending
   push + WhatsApp greetings.
6. Push: FCM token management, topic broadcasts (all customers, scheme members, city), deep links into the app.
7. Bulk messaging: audience builder (all, scheme, overdue, birthday this month, Digi holders, custom CSV import),
   template + schedule, dry-run count, cost estimate, throttled sending, campaign report (sent/delivered/failed).
8. In-app notification inbox for customers; badge counts.
9. Admin-web: Template manager, Reminder rules, Follow-up list, Campaign builder + report, Notification log,
   Sender settings per tenant (provider credentials encrypted).
10. Compliance: unsubscribe/opt-out keyword handling, DLT template-id and sender-id fields, WhatsApp template
    approval status field.

TESTS: reminder schedule generation, quiet hours, retry/backoff, template variable rendering, opt-out respected.
```

**Acceptance checklist**
- [ ] Overdue instalment triggers push → WhatsApp (mock log) → SMS (mock log) on the configured days
- [ ] A bulk campaign to 1,000 mock customers is throttled and reported

---

# PHASE 8 — E-commerce store, orders, delivery, EMI, loyalty, virtual try-on

**Goal:** a branded online catalogue and shop with orders, delivery tracking, EMI, rewards and AR try-on.

**Covers:** #4 E-commerce & digital catalogue, #5 Up to 200 products, #8 Order & delivery tracking, #9 Virtual try-on, #36 EMI, #38 Loyalty, #39 Logistics integration.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Catalogue | Category, Product, Variant (size/purity/weight), Media; image resize via **Thumbnailator**, stored in MinIO, served through CDN-ready URLs |
| Product limit | `PRODUCT_LIMIT` feature flag enforced on create (default 200) |
| Dynamic pricing | Price = metal weight × today's rate × purity + making charge (%, flat or per gram) + stone value + GST, computed live from Phase 5 rates |
| Search/filter | PostgreSQL full-text search + filters (category, metal, weight, price) |
| Cart/Checkout | Server-side cart, address book, pincode serviceability, payment via Phase 4 |
| Orders | State machine: PLACED → CONFIRMED → PACKED → SHIPPED → OUT_FOR_DELIVERY → DELIVERED / CANCELLED / RETURNED |
| Logistics | `LogisticsProvider` interface: Mock + manual AWB, adapters for **Shiprocket / Delhivery** later; tracking webhooks |
| EMI / instalments | In-house instalment plans (pay-in-parts with schedule) reusing the scheme-style schedule engine; optional gateway EMI as an adapter |
| Loyalty | Points ledger (earn rules, redeem rules, tiers, expiry), append-only |
| Virtual try-on | Flutter: `camera` + **google_mlkit_face_mesh_detection** (earrings, necklace, nose pin, maang tikka) and **MediaPipe Hands** via platform channel (rings, bangles); transparent PNG/WebP overlays per product with anchor metadata |

**Prompt**

```text
Implement Phase 8. Follow AGENTS.md.

CATALOGUE (catalog module)
1. Category tree, Product (name, description, metal, purity, gross/net weight, stone weight/value, making charge
   type + value, HUID/hallmark no, SKU, tags, active), Variant, Media gallery. Enforce PRODUCT_LIMIT per tenant.
2. Live price engine: compute price from current rate (Phase 5) + making + stones + GST rule. Return a price
   breakdown ("how this price is calculated") for trust. Cache with Redis, invalidate on rate change.
3. Admin-web: product CRUD with bulk image upload, CSV bulk import/export, drag-sort, featured/new flags,
   banners and collections (e.g., "Wedding", "Daily wear"), stock link to Phase 9 (stub if not yet built).

STORE (customer app)
4. Home (banners, collections, rate ticker), category browse, search + filters, product detail with 360/gallery,
   price breakdown, wishlist, share link, similar items, cart, address book, pincode check, checkout with
   Phase 4 payment, order confirmation.
5. Offer "Pay with my savings scheme" option on matured schemes (voucher applied at checkout).

ORDERS & DELIVERY
6. Order module with state machine, status timeline, cancellation/return rules (configurable), invoice
   generation hook (Phase 9), staff order queue in admin-web with pack/ship actions and AWB entry.
7. LogisticsProvider interface + Mock; tracking page in app with timeline; webhook endpoint to update status;
   pincode serviceability table; shipping charge rules (flat/free above X/by weight).

EMI / INSTALMENTS
8. "Buy in instalments" at checkout: tenant-defined plans (tenure, down payment %, interest/processing fee or 0%),
   schedule generated, each instalment paid via Phase 4, reminders via Phase 7, order released per tenant rule
   (on first payment or on full payment). Reuse the schedule/ledger approach from Phase 3.

LOYALTY
9. Points engine: earn rules (per ₹ spent, per scheme instalment, referral, birthday bonus), redeem rules
   (points -> discount, max % of bill), tiers (Silver/Gold/Platinum), expiry job, append-only points ledger,
   customer rewards screen, admin rule editor and manual adjustment with audit.

VIRTUAL TRY-ON
10. In customer_app, a TryOn feature behind VIRTUAL_TRYON flag: live camera preview with face mesh; place earring/
    necklace overlays using landmark anchors with scale + rotation; ring/bangle try-on using hand landmarks.
    Each product has try-on assets (transparent image + anchor type + scale + offset) uploaded in admin-web
    with a visual anchor editor. Fallback screen when the device is unsupported. Everything on-device; no
    images leave the phone. Capture + share screenshot.

TESTS: price engine (all making-charge types), order state machine, EMI schedule, points ledger, product limit.
```

**Acceptance checklist**
- [ ] Change the gold rate → product prices change
- [ ] Order placed, shipped with AWB, delivered; customer sees the timeline
- [ ] Try-on works on a real Android device with at least earrings and a ring

---

# PHASE 9 — Inventory, low-stock alerts, tag printing, gift inventory, GST invoicing

**Goal:** the shop's back-office: stock, labels, gifts, and legally correct invoices.

**Covers:** #19 Low stock alerts, #30 Gift inventory & gift issue receipts, #34 Tag print, #35 Invoicing with GST.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Inventory | Item-level stock for unique jewellery (tag number per piece) + quantity stock for gifts/consumables, `stock_movement` append-only |
| Low stock alerts | Per-item/category reorder level, scheduled evaluator → Phase 7 staff notifications |
| Tag printing | Label layouts via **OpenPDF** (A4 sheets of labels) and **ZPL/TSPL/ESC-POS** output for label printers; barcode **Code128** + QR via ZXing; staff_app Bluetooth label print |
| Gift inventory | Gift master, stock in/out, issue to customer/scheme maturity/staff with receipt |
| Invoicing | Sequential invoice numbers per branch + financial year, GST engine (CGST+SGST / IGST by state), HSN code, round-off, amount in words, OpenPDF template |
| E-way / e-invoice | Out of scope; leave an adapter hook `EInvoiceProvider` (Mock) |
| Hallmark | HUID field on item and printed on invoice/tag |

**Prompt**

```text
Implement Phase 9 (inventory + invoice modules). Follow AGENTS.md. Tax rates/HSN are configurable per tenant;
do not hard-code percentages (defaults may be seeded, with a note to verify with a CA).

INVENTORY
1. Stock item for unique pieces: tag_no (unique per tenant), product link, metal, purity, gross/net/stone weight,
   HUID, location/counter, status (IN_STOCK, SOLD, RESERVED, ON_APPROVAL, REPAIR). Quantity stock for non-unique
   items (silver coins, accessories). Append-only stock_movement (purchase, sale, transfer, adjustment, return).
2. Branch/counter transfer with in-transit status; physical stock audit screen (scan tags, reconcile, report
   missing/extra).
3. LOW STOCK ALERTS: reorder level per category/item, scheduler evaluates and notifies roles (Phase 7);
   admin-web alert center.
4. TAG PRINT: tag designer (tenant picks fields: shop name, tag no, weight, purity, HUID, price, barcode/QR),
   templates for 2-3 common label sizes, batch print from selected items. Output as printable PDF and as
   printer-language commands; staff_app can print a tag over Bluetooth after scanning/entering an item.
5. GIFT INVENTORY: gift master (name, cost, stock, reorder level), stock-in, GIFT ISSUE flow (to a customer on
   scheme maturity, referral, festival, or to staff) producing a Gift Issue Receipt PDF with signature line and
   decrementing stock; gift report.

GST INVOICING
6. Invoice for counter sales and online orders: customer (with optional GSTIN), items with HSN, metal rate used,
   making charges, stones, discounts, old-gold exchange adjustment, scheme voucher/loyalty redemption, payments
   split (cash/UPI/card/scheme), taxes (CGST+SGST or IGST by place of supply), round-off, totals in words.
7. Invoice numbering (per branch + financial year, gap-free), credit note for returns, cancellation rules with
   audit, PDF with logo/branding, share via WhatsApp/email, reprint.
8. Counter billing screen in staff_app and admin-web: scan tag -> item added -> live price -> payments -> invoice.
9. Link sales to stock (marks item SOLD), to accounts (Phase 10 postings), and to customer timeline + loyalty.

TESTS: GST split correctness (intra vs inter state), round-off, gap-free numbering under concurrency, stock
movement invariants, credit-note flow, tag layout snapshot tests.
```

**Acceptance checklist**
- [ ] Scan a tag, bill it, invoice PDF shows correct GST split, stock moves to SOLD
- [ ] Low stock alert reaches the manager

---

# PHASE 10 — Accounts: day book, cash book, ledgers, incentives, portfolio, purchase plans

**Goal:** the books of the shop, staff incentives, and per-customer portfolio.

**Covers:** #22 Day book/Cash book/Ledger, #32 Incentive master, #13 Customer portfolio, #14 Purchase plan management.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Accounting core | Double-entry `journal_entry` / `journal_line`, chart of accounts per tenant, posting rules via domain events |
| Day book / Cash book | Read models (SQL views / materialized views) over journal lines |
| Ledgers | Party ledger (customer, supplier, agent), account ledger, trial balance |
| Day close | Day-end lock job + cash count + variance entry |
| Incentives | Rule engine (slab, % on sales, % on collection, scheme enrolment bonus) + monthly payout statement |
| Customer portfolio | Aggregation service across schemes, Digi wallet, orders, loyalty |
| Purchase plan | Customer-defined goal (e.g., "wedding necklace by Dec"), target amount/weight, linked scheme/SIP suggestions |
| Export | Apache POI (Excel), OpenPDF |

**Prompt**

```text
Implement Phase 10 (accounts, incentives, portfolio, purchase plan). Follow AGENTS.md.

ACCOUNTS
1. Chart of accounts (seeded jewellery template: Cash, Bank, UPI Clearing, Gold Stock, Silver Stock, Sales,
   Sales Return, Scheme Liability, Digi Wallet Liability, GST Payable, Commission Expense, Incentive Expense,
   Gift Expense, etc.). Journal entries are append-only and balanced (debits = credits enforced in DB + code).
2. Auto-postings from events: payment success, scheme instalment, scheme closure/redemption, digi buy/sell,
   invoice, credit note, refund, agent handover, gift issue, incentive payout. Posting rules are table-driven.
3. DAY BOOK: all vouchers for a date range/branch, filterable, with drill-down to the source document.
4. CASH BOOK: opening, receipts, payments, closing; denomination-wise day-end cash count; variance posting;
   DAY CLOSE locks the date (only OWNER can reopen, audit-logged).
5. LEDGER MANAGEMENT: ledger per account and per party (customer/supplier/agent), trial balance, outstanding
   statements. Manual voucher entry (receipt, payment, journal, contra) with permission control and attachments.
6. Exports: PDF + Excel for every report.

INCENTIVES
7. Incentive master: rules per role/staff/branch (slab by amount or count, % of sales, % of scheme collection,
   fixed per new enrolment, targets with accelerators), effective dates, caps. Engine computes monthly incentive
   per staff with a breakdown, approval workflow, payout posting to accounts, and a statement PDF.
   Agent commission uses the same engine.

PORTFOLIO + PURCHASE PLAN
8. Customer portfolio API + screens: total savings in schemes, Digi gold/silver grams + value, orders, loyalty
   points, upcoming dues, maturity dates, estimated total value today. Staff-side 360 view.
9. Purchase plan: customer creates goals (item/occasion, target date, target weight or amount); the app computes
   a monthly saving suggestion and recommends a matching scheme or Digi SIP; progress tracking; reminders;
   staff can see goals to make targeted offers.

TESTS: journal balance invariant, posting rules per event, day-close locking, incentive slab math, portfolio
aggregation correctness.
```

**Acceptance checklist**
- [ ] Trial balance always balances after a day of mixed transactions
- [ ] Closed day cannot be edited

---

# PHASE 11 — Dashboards, 30+ reports, analytics, AI insights

**Goal:** customer and jeweller dashboards, a full report library, and growth suggestions.

**Covers:** #7 30+ reports, #20 Customer dashboard, #21 Jeweller's AI dashboard, #25 Chit ledger report (UI), #37 Data analytics & financial reports.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Reporting engine | Report definitions (code + metadata) → SQL/materialized views → JSON, with PDF/Excel export (OpenPDF, Apache POI) |
| Scheduling | Scheduled report emails (Phase 7) |
| Dashboards | ECharts (admin-web), fl_chart (mobile) |
| Real-time customer savings | REST + SSE refresh, Drift cache for offline view |
| AI insights | `InsightsProvider` interface: **RuleBasedInsights** (default, free), **OllamaInsights** (local LLM, free), optional cloud LLM adapter later. LLM never gets raw PII; it receives aggregated metrics only |
| Forecasting | Simple statistical models (moving average / seasonal naive) in Java; no paid service |

**Prompt**

```text
Implement Phase 11. Follow AGENTS.md.

REPORT LIBRARY (build at least 32). Each report: filters (date, branch, scheme, staff, agent), table view,
chart where useful, export to PDF + Excel, schedule-by-email option, permission key. Include:
 Schemes: 1 Scheme-wise enrolments, 2 Chit ledger (per chit), 3 Collection summary (daily/monthly), 4 Pending/overdue
 dues, 5 Matured & unredeemed, 6 Closed/redeemed, 7 Defaulters, 8 Scheme liability, 9 Agent-wise collection,
 10 Branch-wise collection, 11 Upcoming maturities.
 Digi: 12 Holdings by customer, 13 Buy/sell summary, 14 SIP status, 15 Payout queue ageing.
 Sales: 16 Sales register, 17 Item/category-wise sales, 18 Staff-wise sales, 19 Old-gold exchange, 20 Returns/
 credit notes, 21 GST summary (output tax by HSN/rate), 22 Online order report, 23 Delivery performance.
 Inventory: 24 Stock summary by tag/category, 25 Low stock, 26 Aging stock, 27 Gift stock & issues, 28 Tag print log.
 Finance: 29 Day book, 30 Cash book, 31 Trial balance, 32 Payment mode summary, 33 Gateway reconciliation,
 34 Incentive statement, 35 Loyalty points liability.
 Customers: 36 Customer growth, 37 Top customers, 38 Birthday/anniversary list, 39 Inactive customers.
Implement via a ReportDefinition registry so adding report #40 needs only a definition, not new plumbing.

CUSTOMER DASHBOARD (app)
1. Home dashboard: total savings across schemes (animated), per-scheme progress, next dues, Digi holdings value,
   points, active orders, quick actions (Pay, Buy Digi, Shop). Savings history timeline with filters, and a
   downloadable statement. Pull-to-refresh and live updates via SSE.

JEWELLER DASHBOARD (admin-web)
2. KPI cards (today/MTD/YTD): collections, new enrolments, sales, online orders, Digi volume, overdue amount,
   scheme liability, cash position. Trend charts, branch/agent leaderboards, heat map of collections by day.
3. AI INSIGHTS panel: InsightsProvider produces plain-language suggestions from aggregated metrics, e.g.:
   "Overdue is rising in Scheme X; send a follow-up to 84 customers", "12 schemes mature next month: prepare
   vouchers/stock", "Sales of lightweight chains up 30%: increase stock", "Customers who haven't paid for 2 months
   are likely to default", "Best days to send offers". Each insight has: title, evidence numbers, suggested
   action, and a one-click action button (e.g., create the follow-up campaign pre-filled in Phase 7).
   Implement RuleBasedInsights fully; implement OllamaInsights as optional that rephrases rule outputs only.
4. Forecast widgets: expected collections next 30 days (from schedules + historical on-time rate), expected
   maturities and redemption cash need.

TESTS: report SQL correctness against seeded fixtures, export formats open correctly, insight rules produce
expected output for fixture data, PII never reaches the LLM prompt (assert in test).
```

**Acceptance checklist**
- [ ] 30+ reports run on seeded data and export
- [ ] AI insight shows at least 5 rule-based suggestions with working action buttons

---

# PHASE 12 — White-label build pipeline, support, hardening, release

**Goal:** turn one codebase into a branded product for each jeweller, safely and repeatably. Add support tooling and production readiness.

**Covers:** #29 24/7 support, #43 Fully branded app, #42 Android & iOS release, #41 UX polish.

**Tech stack for this phase**

| Requirement | Tech |
|---|---|
| Per-tenant app builds | Flutter **flavors** generated by `flutter_flavorizr` + a `tools/onboard-tenant` script (applicationId/bundleId, app name, icon, splash, colours, API base URL, Firebase config) |
| Icons & splash | `flutter_launcher_icons`, `flutter_native_splash` generated from the tenant logo |
| CI build matrix | GitHub Actions matrix over tenants → AAB/APK/IPA; **Fastlane** for store upload |
| Runtime branding | Already done in Phase 1 (config-driven) so a rebuild is only needed for icon/name/bundle id |
| Custom domains | Cloudflare Tunnel / Nginx + per-tenant domain mapping, free TLS (Let's Encrypt / Cloudflare) |
| Support (24/7) | In-app help: FAQ, ticket creation, chat/WhatsApp deep link, call button; ticket module in backend; escalation rules; staff-side inbox. (A truly 24/7 human team is an operations decision, not code; build the tooling.) |
| Security | OWASP ASVS checklist, dependency scanning (Dependabot, Trivy), secrets in env/Vault, rate limiting, CORS, security headers, certificate pinning option |
| Backups | pg_dump + WAL archiving to MinIO, restore drill documented |
| Load testing | k6 scripts |
| Monitoring | Prometheus + Grafana, Sentry, uptime checks |
| Legal | Privacy policy, terms, data-deletion request flow (DPDP-style), consent logs |

**Prompt**

```text
Implement Phase 12. Follow AGENTS.md.

WHITE-LABEL PIPELINE
1. tools/onboard-tenant: a CLI that takes a tenants/<code>/tenant.yaml (name, logo, colours, bundle ids, support
   details, enabled features, API URL, Firebase files) and: creates the tenant via the platform API, seeds default
   roles/schemes/templates, generates Flutter flavors for customer_app and staff_app, generates icons + splash
   from the logo, and writes the CI matrix entry.
2. GitHub Actions workflow: build matrix per tenant -> signed Android AAB + iOS IPA artefacts, version
   injection, Fastlane lanes for Play internal track and TestFlight. Secrets are per-tenant in CI secrets.
3. Per-tenant admin-web: same build, branding and domain from tenant config; custom-domain mapping guide and
   automation.
4. A "Tenant Health" page for the platform super-admin: usage, enabled features, last deploy, error rate,
   storage, notification volume, and billing plan (plan limits e.g. product limit, SMS credits).

SUPPORT
5. Support module: tickets (category, priority, status, attachments), customer in-app help centre (FAQ, raise
   ticket, call/WhatsApp buttons from tenant config), staff inbox with SLA timers, escalation rules, canned
   replies, satisfaction rating, and a knowledge base editor in admin-web.

HARDENING
6. Security review against OWASP ASVS L2: authz tests for every endpoint (tenant + permission), input
   validation, rate limits, secure headers, secrets scan, dependency scan, encrypted-at-rest fields verified.
7. Privacy: consent capture, privacy policy/terms screens (tenant-editable), data export + deletion request flow,
   audit of access to KYC documents.
8. Reliability: DB indexes review (EXPLAIN on top 20 queries), pagination everywhere, backup + restore script and
   a documented restore drill, health checks, graceful shutdown, idempotency review of every job.
9. Performance: k6 load tests for login, rate fetch, payment initiate, collection sync (target numbers in
   docs/PERFORMANCE.md).
10. UX polish pass: elderly-friendly mode, Tamil/Hindi translations completed, screen-reader labels, empty states,
    error messages in plain language, skeleton loaders, offline banners.
11. Documentation: docs/TENANT_ONBOARDING.md (step by step for adding a new jeweller in under a day),
    docs/RUNBOOK.md, docs/API.md (from OpenAPI), docs/DATA_MODEL.md, store listing checklist (screenshots,
    descriptions, privacy labels, test accounts for reviewers).

Deliver: onboard a second demo tenant end to end with a different name/logo/colours and show two distinct
signed builds produced by CI from the same commit.
```

**Acceptance checklist**
- [ ] New tenant onboarded with one config file and one command
- [ ] Two differently branded apps built from the same commit
- [ ] Backup restore drill succeeds

---

## 4. Cross-phase prompts (use any time)

**Resume prompt (start of every new IDE session)**
```text
Read AGENTS.md, docs/ARCHITECTURE.md and docs/PROGRESS.md. Summarise where we are in 10 lines, list what is
stubbed or mocked, and propose the next smallest task for Phase {{N}}. Do not write code until I confirm.
```

**Review prompt (end of each phase)**
```text
Review everything built in Phase {{N}} against AGENTS.md and the Phase {{N}} acceptance checklist. List
violations (tenant isolation, money types, missing feature flag, missing i18n, missing audit, missing tests),
fix them, run all tests, and update docs/PROGRESS.md.
```

**Add-a-feature-for-one-shop prompt (customisation without forking)**
```text
A client needs {{custom requirement}}. Implement it WITHOUT forking: add it behind a new tenant feature flag
or a tenant configuration field, keep default behaviour unchanged for other tenants, add admin-web controls
to configure it, and add tests proving other tenants are unaffected.
```

**Swap-a-provider prompt (when a client brings their own SMS/gateway/digi-gold partner)**
```text
Implement a new adapter {{ProviderName}} for the {{InterfaceName}} interface. Do not change callers. Add
config fields, encrypted credentials per tenant, a contract test shared with the Mock implementation, and a
sandbox test. Document setup steps in docs/PROVIDERS.md.
```

---

## 5. Suggested order and rough effort (solo + AI IDE)

| Phase | Rough effort |
|---|---|
| 0 Foundation | 2–3 days |
| 1 Tenancy, auth, staff, branding | 1–1.5 weeks |
| 2 Customers & KYC | 4–5 days |
| 3 Schemes engine | 2 weeks |
| 4 Payments & receipts | 1 week |
| 5 Rates & Digi | 1–1.5 weeks |
| 6 Agent app & printing | 1 week |
| 7 Notifications | 1–1.5 weeks |
| 8 E-commerce, EMI, loyalty, try-on | 3 weeks |
| 9 Inventory, tags, GST invoices | 1.5–2 weeks |
| 10 Accounts, incentives, portfolio | 1.5 weeks |
| 11 Reports & dashboards & AI | 1.5–2 weeks |
| 12 White-label pipeline & release | 1.5 weeks |

**Build-order tip:** a sellable MVP is **Phases 0–4 + 5 (rates only) + 6 + 7**. That already covers the core gold-savings-scheme business that jewellers pay for. Add e-commerce, accounts and Digi Gold afterwards as upsells controlled by feature flags and pricing plans.

---

## 6. Things to decide before Phase 3 (write them in `docs/DECISIONS.md`)

1. Which gold-scheme types you will launch with (fixed amount, flexible, weight-based).
2. Payment gateway for the first client (Razorpay is assumed).
3. Whether Digi Gold ships in v1 or waits for a licensed partner agreement.
4. SMS provider and DLT registration ownership (yours or each jeweller's).
5. Hosting: your own always-on server vs. a VPS per client; data residency in India.
6. Pricing plans mapped to feature flags (e.g., Basic = schemes + rates; Pro = + e-commerce; Enterprise = + accounts, AI, try-on).
7. Legal review of scheme terms, KYC thresholds, and digital gold disclaimers.
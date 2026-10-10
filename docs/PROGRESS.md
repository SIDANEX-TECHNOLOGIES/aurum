# AURUM Project Progress & Roadmap

## Overview
- **Platform Name:** AURUM (White-Label Jewellery Store Platform)
- **Architecture:** Spring Boot 3 + Java 21 Modular Monolith | Vue 3 + Tailwind Admin | Flutter Mobile Apps
- **Current Status:** Phase 0 Completed

---

## Phase Status Summary

| Phase | Title | Status | Notes |
|---|---|---|---|
| **Phase 0** | Foundation, rules, repo skeleton | **DONE** | Docker Compose, Backend 19 modules, Admin Vue 3, Melos Flutter apps |
| **Phase 1** | Multi-tenancy, white-label engine, auth, staff | Ready to Start | RLS policies, feature flags, OTP & staff login, staff master |
| **Phase 2** | Customer master, KYC, app shell | Pending | Encrypted PAN/Aadhaar, customer 360, app nav shell |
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

## What is Done in Phase 0

1. **Repo Layout & Monorepo Skeleton**:
   - `backend/`, `admin-web/`, `mobile/` (`packages/{core_ui, api_client, core_domain}`, `customer_app`, `staff_app`), `infra/`, `tools/`, `docs/`.
2. **Backend**:
   - Spring Boot 3 + Java 21 modular monolith with 19 domain modules: `tenant`, `auth`, `staff`, `customer`, `scheme`, `payment`, `rates`, `digigold`, `catalog`, `order`, `inventory`, `invoice`, `accounts`, `loyalty`, `notification`, `report`, `insights`, `support`, `audit`.
   - Each module contains `api/`, `domain/`, `service/`, `repo/`, and `package-info.java` stating its public surface.
   - Springdoc OpenAPI 3 with Swagger UI.
   - Actuator with `/actuator/health` and metrics.
   - RFC 7807 Problem Detail `GlobalExceptionHandler`.
   - Standard `ApiResponse<T>` and `PageResponse<T>` envelopes.
   - Flyway migration `V1__init_schema.sql` with `tenants` master table, demo tenant seed, and PostgreSQL RLS function.
   - Unit tests (`TenantServiceTest`) and integration tests (`TenantControllerIntegrationTest`, `AurumApplicationTests`).
3. **Local Infrastructure**:
   - `infra/docker-compose.yml` with PostgreSQL 16, Redis 7, MinIO, MailHog, and Adminer.
   - Root `Makefile` (`make up`, `make down`, `make backend`, `make admin`, `make test`).
   - Root and infra `.env.example`.
4. **Admin-Web**:
   - Vue 3 + Vite + Pinia + Tailwind + vue-i18n.
   - Layout shell: Sidebar, Topbar, Breadcrumbs.
   - Dark/Light mode toggle powered by CSS variables.
   - Dynamic tenant theming via CSS variables (`--brand-primary`, `--brand-accent`).
   - Tenant switcher and Branding Settings live preview.
   - Multilingual support: English (`en`), Tamil (`ta`), Hindi (`hi`).
5. **Mobile (Customer & Staff Apps)**:
   - Melos monorepo workspace.
   - Shared packages:
     - `core_domain`: Enforces `MoneyPaise` (BIGINT paise) and `WeightGrams` (NUMERIC(12,3) milligram precision), and `TenantConfig`.
     - `api_client`: Dio HTTP client with tenant config fetching.
     - `core_ui`: `TenantTheme` generating Material 3 themes with 48dp+ tap targets and 16sp body text; `BrandButton`.
   - `customer_app`: Flutter application displaying dynamic tenant splash screen.
   - `staff_app`: Flutter application displaying agent & counter staff splash screen.
   - Widget tests and domain unit tests passing.
6. **Non-Negotiable Rules**:
   - `AGENTS.md` and `.cursorrules` created and committed.

---

## What is Stubbed / Mocked
- External services (payment gateways, SMS, WhatsApp, Digi Gold, logistics, AI) configured with local Mock interfaces.
- Authentication currently permits open access in Phase 0; Phase 1 will add JWT enforcement and OTP verification.

---

## Next Steps (Phase 1)
- Implement `tenant` module with `tenant_branding`, `tenant_feature` table, and `@RequiresFeature`.
- Implement PostgreSQL Row-Level Security (RLS) enforcement per transaction.
- Implement `auth` module: Customer OTP login, staff password login, JWT + rotating refresh tokens.
- Implement `staff` module: Staff master, branches, and RBAC matrix.

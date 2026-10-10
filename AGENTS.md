# AURUM AI Agent & Engineering Rules

> **CRITICAL ARCHITECTURAL CONSTRAINTS — NON-NEGOTIABLE**
> These rules apply to all code, architecture decisions, migrations, and tests across the AURUM monorepo.

---

## 1. Multi-Tenancy & Data Isolation
- **Every table has `tenant_id` UUID.**
- All queries must be strictly tenant-scoped via PostgreSQL Row-Level Security (RLS) (`SET LOCAL app.current_tenant_id = '...'`) and validated by application-layer `TenantContext` resolved from the verified JWT.
- **NEVER trust a `tenant_id` sent in request bodies or query parameters by the client.** For unauthenticated public endpoints (e.g., initial tenant-config, branding), resolve tenant solely by verified domain or `X-Tenant-Code` header, validated against the database.
- Every tenant isolation rule must be proven with integration tests (Testcontainers). Tenant A must never read or modify Tenant B data.

---

## 2. Financial & Precious Metals Precision
- **Money is stored as `BIGINT` paise (never float / double).** 1 INR = 100 paise. All calculations must use integer math or `BigDecimal` with explicit rounding modes (`RoundingMode.HALF_UP`).
- **Gold and Silver weights are stored as `NUMERIC(12,3)` grams** (milligram precision). Never use floating point numbers for weights.
- Rates per gram are stored as `BIGINT` paise.

---

## 3. Adapter & Mock Architecture (Zero Dev Cost)
- **Every external provider is behind an interface with a local `MOCK` implementation selectable by configuration:**
  - Payment Gateways: `PaymentGateway` (`MockPaymentGateway`, `RazorpayPaymentGateway`, etc.)
  - SMS: `SmsSender` (`MockSmsSender`, `Fast2SmsSender`, `Msg91Sender`, etc.)
  - WhatsApp: `WhatsAppSender` (`MockWhatsAppSender`, `MetaWhatsAppSender`)
  - Email: `EmailSender` (`MockEmailSender`, `SmtpEmailSender`)
  - Live Rates: `RateProvider` (`MockRateProvider`, `ManualRateProvider`, `ApiRateProvider`)
  - Digi Gold / Silver: `DigiGoldProvider` (`MockDigiGoldProvider`)
  - Logistics / Courier: `LogisticsProvider` (`MockLogisticsProvider`)
  - AI Insights: `InsightsProvider` (`RuleBasedInsightsProvider`, `OllamaInsightsProvider`)
- **No vendor SDK may be called outside its adapter package.**
- In `dev` and `test` environments, all adapters default to `MOCK` with ₹0 operational cost.
- Do not introduce paid dependencies or paid cloud APIs without explicit approval.

---

## 4. Feature Flags & Tenant Customization
- Every feature is gated by a per-tenant feature flag (`tenant_feature` table and `@RequiresFeature` annotation / `FeatureService`).
- If a tenant has a feature disabled, the backend returns `403 Forbidden` / `404 Not Found`, and the UI dynamically hides the corresponding tabs, buttons, and navigation routes.
- White-label customizations must never fork the codebase. They must be handled via tenant configuration, dynamic CSS variables, and feature toggles.

---

## 5. Internationalization (i18n)
- Every user-facing string must pass through the localization framework (`vue-i18n` on web, `intl` / ARB on Flutter).
- Initial supported languages: English (`en`), Tamil (`ta`), Hindi (`hi`).
- Numbers, currencies, and dates must be formatted based on tenant locale and Indian numbering system (e.g., Lakhs and Crores: ₹1,00,000).

---

## 6. UX & Accessibility Standards
- **Elderly-Friendly & High Usability:**
  - Minimum tap target size: **48dp x 48dp**.
  - Minimum body text size: **16sp / 1rem**.
  - High contrast ratios (WCAG AA compliance).
  - Maximum **3 taps** to view balance or make an instalment payment.
  - Icons must always be accompanied by descriptive labels.
  - Plain language: Avoid confusing technical or financial jargon.
  - Offline handling: Clear banners and offline cache (Drift SQLite on mobile).

---

## 7. Audit & Immutability
- **Ledgers are append-only:**
  - `scheme_ledger_entry`, `stock_movement`, `wallet_ledger`, `journal_entry`, and `points_ledger` must never have `UPDATE` or `DELETE` endpoints.
  - DB triggers prevent accidental updates/deletions on ledger tables.
- **Audit Logging:**
  - An append-only `audit_log` records every create, update, and delete action on money-related, scheme-related, stock-related, and permission-related entities.
  - Audit records include `tenant_id`, `actor_id`, `actor_type`, `action`, `entity_type`, `entity_id`, `before_state`, `after_state`, `ip_address`, and `timestamp`.

---

## 8. Development Workflow & Quality Gates
- Every phase must end with:
  1. Unit tests for business logic.
  2. Integration tests (Testcontainers for Postgres/Redis).
  3. Clean lint and formatting (`spotless`/`checkstyle`, `eslint`, `flutter analyze`).
  4. Updated documentation in `docs/PROGRESS.md` recording:
     - Completed features
     - Stubbed / Mocked components
     - Next steps and open decisions
- The API uses standard RFC 7807 Problem Details for HTTP errors and a consistent envelope (`ApiResponse<T>`) for JSON responses.

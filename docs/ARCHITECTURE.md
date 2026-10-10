# AURUM — White-Label Jewellery Store Platform Architecture

AURUM is a multi-tenant, white-label jewellery store platform designed to serve multiple jewellers from a single codebase while providing customized branding, features, native apps, and back-office management.

---

## 1. High-Level System Architecture

```mermaid
graph TB
    subgraph Clients["Client Layer"]
        CA["Customer Mobile App<br/>(Flutter iOS & Android)"]
        SA["Staff & Agent Mobile App<br/>(Flutter Bluetooth POS)"]
        AW["Admin Back-Office Web<br/>(Vue 3 + Vite + Tailwind)"]
    end

    subgraph Gateway["Edge & Ingress"]
        CF["Cloudflare / Nginx Ingress<br/>Tenant Domain Routing"]
    end

    subgraph Backend["Spring Boot 3 Modular Monolith (Java 21)"]
        subgraph CoreModules["Core Modules"]
            TenantMod["tenant<br/>(RLS & Feature Flags)"]
            AuthMod["auth<br/>(JWT & OTP)"]
            StaffMod["staff<br/>(Roles & RBAC)"]
            CustomerMod["customer<br/>(KYC & Search)"]
        end

        subgraph BusinessModules["Business Modules"]
            SchemeMod["scheme<br/>(Chit Ledger & Maturity)"]
            PaymentMod["payment<br/>(Gateways & Receipts)"]
            RatesMod["rates<br/>(Gold/Silver Live Rates)"]
            DigiMod["digigold<br/>(Vault Ledger & SIP)"]
            CatalogMod["catalog<br/>(Dynamic Pricing Engine)"]
            OrderMod["order<br/>(Fulfillment & Logistics)"]
            InventoryMod["inventory<br/>(Unique Tags & Barcodes)"]
            InvoiceMod["invoice<br/>(GST & Sequential No)"]
        end

        subgraph SupportModules["Support & Operations"]
            AccountsMod["accounts<br/>(Double-Entry Books)"]
            LoyaltyMod["loyalty<br/>(Points Ledger)"]
            NotifMod["notification<br/>(Push/WhatsApp/SMS)"]
            ReportMod["report<br/>(30+ PDF/Excel Reports)"]
            InsightsMod["insights<br/>(Rule/AI Growth Engine)"]
            SupportMod["support<br/>(Ticketing & Helpdesk)"]
            AuditMod["audit<br/>(Append-Only Audit Log)"]
        end
    end

    subgraph Storage["Infrastructure & Data Layer"]
        PG[("PostgreSQL 16<br/>(Row-Level Security)")]
        RD[("Redis 7<br/>(Cache & Stream)")]
        MN[("MinIO / S3<br/>(Encrypted Docs & Media)")]
        MH["MailHog / SMTP<br/>(Dev & Prod Email)"]
    end

    subgraph Adapters["Adapter Interfaces (Zero Dev Cost Mocks)"]
        PGW["PaymentGateway<br/>(Mock / Razorpay / Cashfree)"]
        SMS["SmsSender<br/>(Mock / Fast2SMS / MSG91)"]
        WA["WhatsAppSender<br/>(Mock / Meta Cloud API)"]
        DG["DigiGoldProvider<br/>(Mock / MMTC / Augmont)"]
        LOG["LogisticsProvider<br/>(Mock / Shiprocket)"]
    end

    CA --> CF
    SA --> CF
    AW --> CF
    CF --> Backend

    Backend --> PG
    Backend --> RD
    Backend --> MN
    Backend --> MH

    PaymentMod --> PGW
    NotifMod --> SMS
    NotifMod --> WA
    DigiMod --> DG
    OrderMod --> LOG
```

---

## 2. Multi-Tenancy Isolation (Postgres RLS)

```mermaid
sequenceDiagram
    autonumber
    actor Client as Customer / Staff Client
    participant Filter as TenantResolutionFilter
    participant Ctx as TenantContext
    participant DB as PostgreSQL (RLS)

    Client->>Filter: HTTP Request (JWT or X-Tenant-Code)
    Filter->>Filter: Resolve & Validate tenant_id from JWT claims
    Filter->>Ctx: Set TenantContext(tenant_id)
    Filter->>DB: SET LOCAL app.current_tenant_id = 'tenant_id'
    Note over DB: All SELECT, INSERT, UPDATE, DELETE<br/>strictly filtered by tenant_id automatically
    DB-->>Filter: Filtered results
    Filter-->>Client: Tenant-isolated JSON response
```

---

## 3. Directory Layout

```
aurum/
├── AGENTS.md                      # AI Agent & architecture non-negotiable rules
├── .cursorrules                   # Mirror of AGENTS.md for IDE tooling
├── Makefile                       # Developer commands (up, down, backend, admin, test)
├── infra/                         # Docker Compose (Postgres 16, Redis 7, MinIO, MailHog, Adminer)
├── backend/                       # Spring Boot 3 + Java 21 modular monolith
│   ├── src/main/java/com/aurum/
│   │   ├── common/                # ApiResponse, PageResponse, GlobalExceptionHandler, SecurityConfig
│   │   ├── tenant/                # Multi-tenancy, branding, feature flags
│   │   ├── auth/                  # OTP, password, JWT, rotating refresh
│   │   ├── staff/                 # Staff master, RBAC permissions
│   │   ├── customer/              # Customer CRUD, encrypted KYC
│   │   ├── scheme/                # Chit plans, ledger, maturity, redemption
│   │   ├── payment/               # Gateway adapters, receipts, webhooks
│   │   ├── rates/                 # Live rates, alerts, chart history
│   │   ├── digigold/              # Digital metal vault, SIP
│   │   ├── catalog/               # Jewellery catalog, dynamic pricing
│   │   ├── order/                 # Order lifecycle, logistics adapters
│   │   ├── inventory/             # Item tags, stock movements, barcodes
│   │   ├── invoice/               # GST compliance, PDF invoicing
│   │   ├── accounts/              # Double-entry books, day book, incentives
│   │   ├── loyalty/               # Rewards, points ledger
│   │   ├── notification/          # Push, WhatsApp, SMS, templates
│   │   ├── report/                # 30+ reports, Apache POI, OpenPDF
│   │   ├── insights/              # Rule-based & Ollama AI suggestions
│   │   ├── support/               # 24/7 ticketing, SLA tracking
│   │   └── audit/                 # Append-only audit logging
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/          # Flyway SQL migrations (V1__init_schema.sql)
├── admin-web/                     # Vue 3 + Vite + Pinia + Tailwind + vue-i18n
├── mobile/                        # Melos monorepo
│   ├── packages/
│   │   ├── core_domain/           # Shared models (MoneyPaise, WeightGrams, TenantConfig)
│   │   ├── api_client/            # Dio-based API client
│   │   └── core_ui/               # Design system & TenantTheme
│   ├── customer_app/              # Flutter customer app
│   └── staff_app/                 # Flutter staff & agent app
├── docs/                          # ARCHITECTURE.md, PROGRESS.md, API.md
└── tools/                         # White-label build scripts
```

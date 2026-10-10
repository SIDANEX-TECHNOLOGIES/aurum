# AURUM Performance & Scalability Architecture

This document outlines performance standards, latency budgets, database indexing strategies, connection pool sizing, and caching architecture designed to withstand peak festival surges (e.g., Akshaya Tritiya & Dhanteras).

---

## 1. Latency Budgets & Target SLAs

| Endpoint Category | Latency Budget (p95) | Latency Budget (p99) | Caching Strategy |
| :--- | :--- | :--- | :--- |
| **Bullion Rates Ticker** (`/api/v1/rates/live`) | < 30ms | < 60ms | Redis Key Cache (TTL: 30s) + CDN Edge |
| **Tenant Config & Branding** (`/api/v1/tenants/config`) | < 25ms | < 50ms | Redis Cluster + Browser HTTP Cache |
| **Chit Passbook Ledger** (`/api/v1/enrolments/{id}`) | < 65ms | < 120ms | Database Read Replica + RLS |
| **POS Billing / GST Invoice** (`/api/v1/invoices`) | < 100ms | < 200ms | Primary DB Transactional |
| **Digi Gold Vault Balance** (`/api/v1/digigold/balance`) | < 45ms | < 90ms | Read-through Redis Cache |
| **Catalog Search & Filtering** (`/api/v1/catalog/products`) | < 80ms | < 150ms | Gin Indexing + Redis |

---

## 2. Multi-Tier Caching Architecture

```
[Mobile / Web Client]
          │
          ▼
[Cloudflare CDN Edge Cache] ── (Tenant Branding, Static Assets, Public Bullion Rates)
          │
          ▼
[Spring Boot Reverse Proxy]
          │
          ▼
[Redis Tier (In-Memory)] ────── (JWT Blacklist, Rate Ticks, Feature Flags, User Roles)
          │
          ▼
[PostgreSQL 16 Primary] ─────── (Append-Only Ledgers, RLS Scoped Queries, POS Bills)
```

### Key Cache Invalidation Rules
- **Tenant Feature Flags:** Cached with TTL 1 hour. Evicted instantly via Spring `@CacheEvict` when Super Admin alters toggles in `TenantHealthAdminView` or `FeaturesView`.
- **Live Metal Rates:** Cached in Redis key `tenant:{id}:rates:live` updated asynchronously on every incoming ticker tick.

---

## 3. Database Connection Pooling (HikariCP)

For high-throughput POS billing and mobile chit collection surges:

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 50
      minimum-idle: 15
      idle-timeout: 300000 # 5 minutes
      max-lifetime: 1200000 # 20 minutes
      connection-timeout: 10000 # 10 seconds
      leak-detection-threshold: 2000 # 2 seconds alert
```

---

## 4. Indexing & Query Optimizations

1. **Compound Tenant Isolation Indexes:**
   Every high-frequency table contains composite indexes starting with `tenant_id`:
   - `CREATE INDEX idx_scheme_ledger_tenant_enrolment ON scheme_ledger_entry(tenant_id, enrolment_id, created_at DESC);`
   - `CREATE INDEX idx_stock_items_tenant_barcode ON stock_items(tenant_id, barcode);`
   - `CREATE INDEX idx_invoices_tenant_number ON invoices(tenant_id, invoice_number);`
   - `CREATE INDEX idx_metal_rates_tenant_metal_purity ON metal_rates(tenant_id, metal, purity, effective_at DESC);`
2. **PostgreSQL RLS Execution Cost:**
   `SET LOCAL app.current_tenant_id = '...'` leverages STABLE function `current_app_tenant_id()`, evaluated once per query with negligible overhead (<0.2ms).

---

## 5. Festival Surge Readiness (Akshaya Tritiya Checklist)

Jeweller stores experience 10x-20x payment and jewellery catalog browsing volumes on Akshaya Tritiya:
- **Autoscaling:** Pre-scale backend pods from 3 to 12 instances 24 hours prior to auspicious muhurat.
- **Circuit Breaker on External Gateways:** In case of bank payment gateway timeouts, fallback to UPI QR dynamic intents and queue offline payment webhook processing via Redis Streams.
- **Read-Heavy Catalog Optimization:** Enable PostgreSQL unlogged query read replicas for non-financial product browsing.

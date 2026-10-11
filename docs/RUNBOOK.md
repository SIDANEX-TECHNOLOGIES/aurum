# AURUM Production Operations & Runbook

This guide contains operational protocols, monitoring guidelines, incident response procedures, and disaster recovery runbooks for operating AURUM in production.

---

## 1. Architecture & Multi-Tenancy Guarantees

AURUM enforces strict multi-tenancy at both database and application layers:

- **PostgreSQL Row-Level Security (RLS):** Every table has `tenant_id UUID`. All sessions execute `SET LOCAL app.current_tenant_id = '<uuid>'`.
- **JWT Claims Validation:** Application resolves tenant solely from verified JWT tokens. Client-provided `tenant_id` in request bodies or query parameters is strictly ignored (Rule 1).
- **Append-Only Financial Ledgers:** DB triggers prevent any `UPDATE` or `DELETE` on ledger tables (`scheme_ledger_entry`, `stock_movement`, `wallet_ledger`, `audit_log`, `points_ledger`).

---

## 2. Daily End-of-Day (EOD) Reconciliation

Run automated EOD financial reconciliation every midnight (23:45 IST):

```bash
# Trigger reconciliation job across all active tenants
curl -X POST https://api.aurum.gold/api/v1/super-admin/jobs/eod-reconciliation \
  -H "Authorization: Bearer <SUPER_ADMIN_JWT>"
```

### Reconciliation Checklist
1. **Chit Instalments vs Payment Gateway Settlements:**
   - Sum of `payment_transactions` with status `SUCCESS` must equal sum of `scheme_ledger_entry` credit amounts.
   - Any discrepancy (> ₹0.00) triggers automated alert to `#ops-reconciliation`.
2. **Physical Stock vs Ledger Balances:**
   - Audit `stock_items` vs `stock_movements`. Verify weight in grams equals tag total.
3. **Agent Cash Collections:**
   - Verify all field collection visits have corresponding handover settlement vouchers approved by branch manager.

---

## 3. Bullion Rate Feeds & Circuit Breakers

Live gold and silver rates are refreshed every 60 seconds during market hours (09:00 - 23:30 IST).

### Rate Circuit Breaker Rules
- **Volatility Filter:** If live rate changes by > 3% in a single tick, circuit breaker engages:
  1. Rate tick is held in `PENDING_REVIEW` status.
  2. Rate locking for new chit enrolments falls back to previous confirmed 15-minute average.
  3. Push alert dispatched to Jeweller Store Owner.
- **Provider Outage Fallback:**
  - If IBJA API rate provider returns 3 consecutive HTTP 5xx errors or timeouts (> 2000ms), system falls back automatically to secondary provider or manual owner rate override.

---

## 4. Database Backup & Disaster Recovery (DR)

### Automated Daily Snapshots
- Backups are taken daily at 02:00 IST using custom PostgreSQL format with SHA-256 verification:
  ```bash
  ./tools/db-backup-restore.sh backup
  ```
- Backups are mirrored to geo-replicated offsite object storage (AWS S3 Glacier / GCP Cloud Storage Coldline) with 30-day retention.

### Point-In-Time Disaster Recovery Procedure
In the event of database failure or corrupted instance:
1. Provision clean PostgreSQL 16+ instance.
2. Verify backup archive integrity:
   ```bash
   ./tools/db-backup-restore.sh verify ./backups/aurum_full_<latest>.dump
   ```
3. Restore database:
   ```bash
   ./tools/db-backup-restore.sh restore ./backups/aurum_full_<latest>.dump
   ```
4. Run Flyway migration validation:
   ```bash
   ./gradlew flywayInfo
   ```

---

## 5. DPDP Act 2023 & GDPR Compliance Procedure

Under the Digital Personal Data Protection Act 2023:
1. **Right to Data Portability (Export):**
   - Customer submits export request via mobile app or `/api/v1/support/privacy/requests`.
   - Run isolated single-tenant export:
     ```bash
     ./tools/db-backup-restore.sh backup-tenant <tenant-uuid>
     ```
   - Provide encrypted JSON archive download link valid for 48 hours.
2. **Right to Erasure (Account Deletion):**
   - Verify customer has zero active chit enrolments and zero pending bullion vault balance.
   - Pseudonymize personal identifiers (name, phone, Aadhaar hash) while preserving financial ledger entries for mandatory 7-year GST/PMLA statutory compliance.

---

## 6. Observability, APM & Incident Response

AURUM includes a self-hosted, enterprise-grade observability stack with Prometheus, Grafana, Loki, Promtail, and Alertmanager.

### Service Port Map & Access
| Service | URL | Credentials | Purpose |
| :--- | :--- | :--- | :--- |
| **Grafana** | `http://localhost:3000` | `admin` / `admin_aurum_2026` | Unified Dashboards & Loki Log Stream |
| **Prometheus** | `http://localhost:9090` | Public / Internal | Metrics Scraper & PromQL Explorer |
| **Alertmanager** | `http://localhost:9093` | Public / Internal | Incident Dispatcher & Alert Status |
| **Actuator Feed**| `http://localhost:8080/actuator/prometheus` | Permitted | Raw Prometheus scrape endpoint |

### Operational Commands
```bash
# Start monitoring containers
make monitoring-up

# Stop monitoring containers
make monitoring-down

# View container logs
docker compose -f infra/docker-compose.yml logs -f prometheus grafana
```

### Pre-Configured Dashboards
1. **AURUM Executive Platform Overview** (`aurum-executive-overview`):
   - Real-time HTTP throughput (req/s), 5xx error percentage, and latency percentiles (p50, p95, p99).
2. **AURUM JVM & Database Infrastructure** (`aurum-jvm-database`):
   - HikariCP active/idle pool connections, pending thread requests, JVM heap usage, and CPU percentages.
3. **AURUM Business & Precious Metals Telemetry** (`aurum-business-telemetry`):
   - Chit savings collection volume in paise, e-commerce orders placed, and bullion rate provider lock latency.

### Incident Remediation Protocols
1. **`HighHttp5xxErrorRate` (Alert > 2% 5xx over 2m):**
   - Check Grafana Loki logs filtered by `level="ERROR"`.
   - Inspect database connectivity and recent deployment errors.
2. **`HikariPoolNearExhaustion` (Alert > 85% utilization):**
   - Run `SELECT * FROM pg_stat_activity WHERE state != 'idle'` in PostgreSQL.
   - Check for uncommitted transactions or slow analytical queries blocking the pool.
3. **`StaleBullionRates` (Alert > 5m without rate tick):**
   - Verify IBJA / GoldAPI credentials in `.env`.
   - Trigger manual fallback rate update via Admin Web > Bullion Rates.
4. **`ConsecutivePaymentFailures` (Alert > 5 payment failures in 5m):**
   - Check Razorpay / Cashfree webhook status and gateway latency.


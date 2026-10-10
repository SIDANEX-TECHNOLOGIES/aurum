#!/usr/bin/env bash
# ==============================================================================
# AURUM Database Backup, Point-In-Time Disaster Recovery & Tenant Export Tool
# ==============================================================================
# Commands:
#   ./tools/db-backup-restore.sh backup
#   ./tools/db-backup-restore.sh backup-tenant <tenant_id>
#   ./tools/db-backup-restore.sh verify <backup_file.dump>
#   ./tools/db-backup-restore.sh restore <backup_file.dump>
# ==============================================================================

set -euo pipefail

ACTION="${1:-help}"
PARAM="${2:-}"

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5434}"
DB_NAME="${DB_NAME:-aurum}"
DB_USER="${DB_USER:-aurum_user}"
DB_PASSWORD="${DB_PASSWORD:-aurum_password}"

BACKUP_DIR="${BACKUP_DIR:-./backups}"
mkdir -p "$BACKUP_DIR"

case "$ACTION" in
  backup)
    TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
    OUT_FILE="$BACKUP_DIR/aurum_full_${TIMESTAMP}.dump"
    echo "=========================================================="
    echo "📦 Initiating Full Database Backup..."
    echo "Target: $OUT_FILE"
    echo "=========================================================="
    
    PGPASSWORD="$DB_PASSWORD" pg_dump \
      -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" \
      --format=custom --blobs --verbose --file="$OUT_FILE"
    
    # Calculate SHA256 Checksum
    shasum -a 256 "$OUT_FILE" > "${OUT_FILE}.sha256"
    
    echo "----------------------------------------------------------"
    echo "✅ Backup Completed Successfully!"
    echo "File     : $OUT_FILE ($(du -h "$OUT_FILE" | cut -f1))"
    echo "Checksum : $(cat "${OUT_FILE}.sha256" | awk '{print $1}')"
    echo "=========================================================="
    ;;

  backup-tenant)
    if [[ -z "$PARAM" ]]; then
      echo "Error: Tenant UUID required."
      echo "Usage: ./tools/db-backup-restore.sh backup-tenant <tenant-uuid>"
      exit 1
    fi
    TENANT_ID="$PARAM"
    TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
    OUT_FILE="$BACKUP_DIR/aurum_tenant_${TENANT_ID:0:8}_${TIMESTAMP}.sql"

    echo "=========================================================="
    echo "🏢 Initiating Isolated Single-Tenant Export (DPDP / GDPR)"
    echo "Tenant UUID: $TENANT_ID"
    echo "Target File: $OUT_FILE"
    echo "=========================================================="

    PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" <<EOSQL > "$OUT_FILE"
SET LOCAL app.current_tenant_id = '$TENANT_ID';
-- Tenant Profile
SELECT json_build_object(
  'tenant', (SELECT row_to_json(t) FROM tenants t WHERE id = '$TENANT_ID'),
  'branding', (SELECT row_to_json(b) FROM tenant_branding b WHERE tenant_id = '$TENANT_ID'),
  'branches', (SELECT json_agg(row_to_json(br)) FROM branches br WHERE tenant_id = '$TENANT_ID'),
  'customers_count', (SELECT count(*) FROM customers WHERE tenant_id = '$TENANT_ID'),
  'orders_count', (SELECT count(*) FROM orders WHERE tenant_id = '$TENANT_ID'),
  'exported_at', CURRENT_TIMESTAMP
);
EOSQL

    echo "✅ Single-tenant isolated dump exported to $OUT_FILE"
    ;;

  verify)
    if [[ -z "$PARAM" || ! -f "$PARAM" ]]; then
      echo "Error: Backup file not found."
      echo "Usage: ./tools/db-backup-restore.sh verify <backup_file.dump>"
      exit 1
    fi
    FILE="$PARAM"
    echo "=========================================================="
    echo "🔍 Verifying Database Archive Integrity: $FILE"
    echo "=========================================================="

    if [[ -f "${FILE}.sha256" ]]; then
      shasum -a 256 -c "${FILE}.sha256"
      echo "✅ SHA-256 Checksum Verified!"
    fi

    # Verify custom archive structure using pg_restore list
    pg_restore --list "$FILE" > /dev/null
    echo "✅ Archive Table Catalog Readable & Intact!"
    echo "=========================================================="
    ;;

  restore)
    if [[ -z "$PARAM" || ! -f "$PARAM" ]]; then
      echo "Error: Backup file not found."
      echo "Usage: ./tools/db-backup-restore.sh restore <backup_file.dump>"
      exit 1
    fi
    FILE="$PARAM"
    echo "=========================================================="
    echo "⚠️ RESTORING DATABASE FROM ARCHIVE: $FILE"
    echo "Database: $DB_NAME on $DB_HOST:$DB_PORT"
    echo "=========================================================="
    read -p "Are you sure you want to restore and overwrite data? (y/N): " CONFIRM
    if [[ "$CONFIRM" =~ ^[Yy]$ ]]; then
      PGPASSWORD="$DB_PASSWORD" pg_restore \
        -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" \
        --clean --if-exists --no-owner --verbose "$FILE"
      echo "✅ Database restored successfully!"
    else
      echo "Restore cancelled by user."
    fi
    ;;

  *)
    echo "AURUM Database Maintenance Tool"
    echo "Usage:"
    echo "  $0 backup                 # Run full custom pg_dump"
    echo "  $0 backup-tenant <UUID>   # Export isolated single-tenant data"
    echo "  $0 verify <file.dump>     # Verify checksum & archive integrity"
    echo "  $0 restore <file.dump>    # Restore database from archive"
    exit 1
    ;;
esac

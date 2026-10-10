package com.aurum.report.api;

import lombok.Builder;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ReportDtos {

    public enum ReportCategory {
        SCHEMES,
        DIGI_GOLD,
        SALES,
        INVENTORY,
        FINANCE,
        CUSTOMERS
    }

    public enum ColumnType {
        TEXT,
        NUMBER,
        CURRENCY_PAISE,
        WEIGHT_GRAMS,
        DATE,
        STATUS
    }

    @Builder
    public record ReportColumn(
            String key,
            String label,
            ColumnType type,
            int width
    ) {}

    @Builder
    public record ReportMetadataDto(
            String code,
            String title,
            ReportCategory category,
            String description,
            String permissionKey,
            List<ReportColumn> columns
    ) {}

    @Builder
    public record ReportFilterRequest(
            LocalDate startDate,
            LocalDate endDate,
            UUID branchId,
            String metal,
            String status,
            String searchTerm,
            Integer page,
            Integer size
    ) {}

    @Builder
    public record ReportDataResult(
            String reportCode,
            String title,
            ReportCategory category,
            List<ReportColumn> columns,
            List<Map<String, Object>> rows,
            long totalRows,
            Map<String, Object> summaryMetrics
    ) {}

    @Builder
    public record CreateReportScheduleRequest(
            String reportCode,
            String reportName,
            String frequency, // DAILY, WEEKLY, MONTHLY
            String recipientEmails,
            String format, // PDF, CSV
            Map<String, Object> filterParams
    ) {}

    @Builder
    public record ReportScheduleDto(
            UUID id,
            String reportCode,
            String reportName,
            String frequency,
            String recipientEmails,
            String format,
            boolean active,
            String createdAt
    ) {}
}

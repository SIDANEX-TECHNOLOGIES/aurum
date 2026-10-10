package com.aurum.report.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.context.TenantContext;
import com.aurum.report.api.ReportDtos.*;
import com.aurum.report.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<ReportMetadataDto>>> listReports() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.listReports()));
    }

    @GetMapping("/{code}")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ReportMetadataDto>> getReportMetadata(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getReportMetadata(code)));
    }

    @PostMapping("/{code}/run")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ReportDataResult>> runReport(
            @PathVariable String code,
            @RequestBody(required = false) ReportFilterRequest filter
    ) {
        UUID tenantId = TenantContext.getTenantId();
        ReportFilterRequest req = filter != null ? filter : ReportFilterRequest.builder().build();
        return ResponseEntity.ok(ApiResponse.ok(reportService.runReport(tenantId, code, req)));
    }

    @GetMapping("/{code}/export/pdf")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<byte[]> exportReportPdf(
            @PathVariable String code,
            @ModelAttribute ReportFilterRequest filter
    ) {
        UUID tenantId = TenantContext.getTenantId();
        ReportFilterRequest req = filter != null ? filter : ReportFilterRequest.builder().build();
        byte[] pdfBytes = reportService.generateReportPdf(tenantId, code, req);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + code.toLowerCase() + "_report.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/{code}/export/csv")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<byte[]> exportReportCsv(
            @PathVariable String code,
            @ModelAttribute ReportFilterRequest filter
    ) {
        UUID tenantId = TenantContext.getTenantId();
        ReportFilterRequest req = filter != null ? filter : ReportFilterRequest.builder().build();
        byte[] csvBytes = reportService.generateReportCsv(tenantId, code, req);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + code.toLowerCase() + "_report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }

    @GetMapping("/schedules")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<ReportScheduleDto>>> listSchedules() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(reportService.listSchedules(tenantId)));
    }

    @PostMapping("/schedules")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ReportScheduleDto>> createSchedule(
            @RequestBody CreateReportScheduleRequest request
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(reportService.createSchedule(tenantId, request)));
    }
}

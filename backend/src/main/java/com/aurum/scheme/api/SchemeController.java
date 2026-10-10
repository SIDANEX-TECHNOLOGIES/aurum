package com.aurum.scheme.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.api.PageResponse;
import com.aurum.common.context.TenantContext;
import com.aurum.scheme.api.SchemeDtos.*;
import com.aurum.scheme.service.ChitPdfService;
import com.aurum.scheme.service.SchemeService;
import com.aurum.tenant.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/schemes")
@RequiredArgsConstructor
@Tag(name = "Gold Savings Schemes", description = "Chit fund engine, enrolments, append-only ledgers, and redemption vouchers")
public class SchemeController {

    private final SchemeService schemeService;
    private final ChitPdfService pdfService;
    private final TenantService tenantService;

    // --- Scheme Plans ---

    @PostMapping("/plans")
    @Operation(summary = "Create a new scheme plan (Fixed, Flexible, Weight Accumulation)")
    public ResponseEntity<ApiResponse<SchemePlanResponse>> createPlan(
            @Valid @RequestBody CreateSchemePlanRequest req) {
        SchemePlanResponse plan = schemeService.createSchemePlan(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(plan));
    }

    @GetMapping("/plans")
    @Operation(summary = "List all scheme plans for the tenant")
    public ResponseEntity<ApiResponse<List<SchemePlanResponse>>> getPlans(
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(ApiResponse.ok(schemeService.getSchemePlans(activeOnly)));
    }

    @GetMapping("/plans/{id}")
    @Operation(summary = "Get scheme plan by ID")
    public ResponseEntity<ApiResponse<SchemePlanResponse>> getPlanById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(schemeService.getSchemePlanById(id)));
    }

    @GetMapping("/plans/{id}/preview-schedule")
    @Operation(summary = "Preview instalment schedules and projected bonus without enrolling")
    public ResponseEntity<ApiResponse<PreviewScheduleResponse>> previewSchedule(
            @PathVariable UUID id,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) Long commitmentPaise) {
        return ResponseEntity.ok(ApiResponse.ok(schemeService.previewSchedule(id, startDate, commitmentPaise)));
    }

    // --- Enrolments ---

    @PostMapping("/enrolments")
    @Operation(summary = "Enrol a customer into a scheme plan")
    public ResponseEntity<ApiResponse<SchemeEnrolmentResponse>> enrolCustomer(
            @Valid @RequestBody EnrolSchemeRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        SchemeEnrolmentResponse enrolment = schemeService.enrolCustomer(req, actorId, "STAFF");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(enrolment));
    }

    @GetMapping("/enrolments")
    @Operation(summary = "Search and paginate scheme enrolments")
    public ResponseEntity<ApiResponse<PageResponse<SchemeEnrolmentResponse>>> searchEnrolments(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<SchemeEnrolmentResponse> result = schemeService.searchEnrolments(
                status, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @GetMapping("/enrolments/{id}")
    @Operation(summary = "Get chit details, full instalment schedule & append-only ledger")
    public ResponseEntity<ApiResponse<ChitLedgerReportResponse>> getEnrolmentReport(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(schemeService.getChitLedgerReport(id)));
    }

    @GetMapping(value = "/enrolments/{id}/statement/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download official PDF passbook statement")
    public ResponseEntity<byte[]> downloadStatementPdf(@PathVariable UUID id) {
        ChitLedgerReportResponse report = schemeService.getChitLedgerReport(id);
        UUID tenantId = TenantContext.getTenantId();
        String storeName = tenantService.getTenantConfigById(tenantId)
                .map(c -> c.getDisplayName() != null ? c.getDisplayName() : c.getName())
                .orElse("AURUM Jewellers");

        byte[] pdfBytes = pdfService.generateChitStatementPdf(report, storeName);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "chit-statement-" + report.getEnrolment().getEnrolmentNumber() + ".pdf");
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    @PostMapping("/enrolments/{id}/payments")
    @Operation(summary = "Record an instalment payment (cash, UPI, card, bank)")
    public ResponseEntity<ApiResponse<ChitLedgerReportResponse>> recordPayment(
            @PathVariable UUID id,
            @Valid @RequestBody RecordPaymentRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        ChitLedgerReportResponse report = schemeService.recordPayment(id, req, actorId, "STAFF");
        return ResponseEntity.ok(ApiResponse.ok(report));
    }

    @PostMapping("/enrolments/{id}/redeem")
    @Operation(summary = "Request redemption for a scheme enrolment")
    public ResponseEntity<ApiResponse<RedemptionVoucherResponse>> requestRedemption(
            @PathVariable UUID id,
            @RequestBody(required = false) RequestRedemptionRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        RedemptionVoucherResponse voucher = schemeService.requestRedemption(
                id, req != null ? req : new RequestRedemptionRequest(), actorId);
        return ResponseEntity.ok(ApiResponse.ok(voucher));
    }

    @GetMapping("/customers/{customerId}/enrolments")
    @Operation(summary = "List all enrolments for a customer")
    public ResponseEntity<ApiResponse<List<SchemeEnrolmentResponse>>> getCustomerEnrolments(
            @PathVariable UUID customerId) {
        return ResponseEntity.ok(ApiResponse.ok(schemeService.getEnrolmentsByCustomerId(customerId)));
    }

    // --- Redemption Vouchers ---

    @GetMapping("/vouchers/pending")
    @Operation(summary = "List pending redemption vouchers for staff review queue")
    public ResponseEntity<ApiResponse<PageResponse<RedemptionVoucherResponse>>> getPendingVouchers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<RedemptionVoucherResponse> result = schemeService.getPendingVouchers(
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @GetMapping("/vouchers/{id}")
    @Operation(summary = "Get voucher details by ID")
    public ResponseEntity<ApiResponse<RedemptionVoucherResponse>> getVoucherById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(schemeService.getVoucherById(id)));
    }

    @PostMapping("/vouchers/{id}/review")
    @Operation(summary = "Staff approval or rejection of a redemption voucher")
    public ResponseEntity<ApiResponse<RedemptionVoucherResponse>> reviewRedemption(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewRedemptionRequest req,
            Authentication auth) {
        UUID staffId = auth != null ? UUID.fromString(auth.getName()) : null;
        RedemptionVoucherResponse voucher = schemeService.reviewRedemption(id, req, staffId);
        return ResponseEntity.ok(ApiResponse.ok(voucher));
    }

    @PostMapping("/vouchers/consume")
    @Operation(summary = "Store counter redemption (Scan QR or enter voucher code)")
    public ResponseEntity<ApiResponse<RedemptionVoucherResponse>> consumeVoucher(
            @Valid @RequestBody ConsumeVoucherRequest req,
            Authentication auth) {
        UUID staffId = auth != null ? UUID.fromString(auth.getName()) : null;
        RedemptionVoucherResponse voucher = schemeService.consumeVoucher(req, staffId);
        return ResponseEntity.ok(ApiResponse.ok(voucher));
    }

    @GetMapping(value = "/vouchers/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "Generate QR verification code PNG image for a voucher")
    public ResponseEntity<byte[]> getVoucherQrPng(@PathVariable UUID id) {
        RedemptionVoucherResponse voucher = schemeService.getVoucherById(id);
        byte[] qrBytes = pdfService.generateQrCodePng(voucher.getQrVerificationToken(), 300, 300);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        return new ResponseEntity<>(qrBytes, headers, HttpStatus.OK);
    }

    // --- Customer Self-Service Endpoints ---

    @GetMapping("/my-schemes")
    @Operation(summary = "Current customer schemes list")
    public ResponseEntity<ApiResponse<List<SchemeEnrolmentResponse>>> getMySchemes(Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(ApiResponse.ok(schemeService.getEnrolmentsByCustomerId(customerId)));
    }

    @PostMapping("/my-schemes/enrol")
    @Operation(summary = "Customer self-enrolment into a scheme plan")
    public ResponseEntity<ApiResponse<SchemeEnrolmentResponse>> selfEnrol(
            @Valid @RequestBody EnrolSchemeRequest req,
            Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        req.setCustomerId(customerId);
        SchemeEnrolmentResponse enrolment = schemeService.enrolCustomer(req, customerId, "CUSTOMER");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(enrolment));
    }

    @GetMapping("/my-schemes/{id}")
    @Operation(summary = "Customer view of scheme ledger passbook")
    public ResponseEntity<ApiResponse<ChitLedgerReportResponse>> getMySchemeDetails(
            @PathVariable UUID id,
            Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        ChitLedgerReportResponse report = schemeService.getChitLedgerReport(id);
        if (!report.getEnrolment().getCustomerId().equals(customerId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(ApiResponse.ok(report));
    }

    @PostMapping("/my-schemes/{id}/redeem")
    @Operation(summary = "Customer self-redemption request")
    public ResponseEntity<ApiResponse<RedemptionVoucherResponse>> selfRedeem(
            @PathVariable UUID id,
            @RequestBody(required = false) RequestRedemptionRequest req,
            Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        RedemptionVoucherResponse voucher = schemeService.requestRedemption(
                id, req != null ? req : new RequestRedemptionRequest(), customerId);
        return ResponseEntity.ok(ApiResponse.ok(voucher));
    }
}

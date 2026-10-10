package com.aurum.invoice.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.api.PageResponse;
import com.aurum.common.context.TenantContext;
import com.aurum.invoice.api.InvoiceDtos.*;
import com.aurum.invoice.service.InvoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@Tag(name = "GST Invoicing", description = "Counter sales billing, tax invoices, old gold adjustments and credit notes")
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping
    @Operation(summary = "Generate GST Tax Invoice for counter sale or online order")
    public ResponseEntity<ApiResponse<InvoiceDto>> createInvoice(@Valid @RequestBody CreateInvoiceRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        InvoiceDto dto = invoiceService.createInvoice(tenantId, request, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto));
    }

    @GetMapping
    @Operation(summary = "List invoices for store tenant")
    public ResponseEntity<ApiResponse<PageResponse<InvoiceDto>>> listInvoices(@PageableDefault(size = 30) Pageable pageable) {
        UUID tenantId = TenantContext.getTenantId();
        var page = invoiceService.listInvoices(tenantId, pageable);
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(page)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch invoice details by ID")
    public ResponseEntity<ApiResponse<InvoiceDto>> getInvoice(@PathVariable UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        InvoiceDto dto = invoiceService.getInvoice(tenantId, id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/{id}/pdf")
    @Operation(summary = "Download official GST Tax Invoice PDF with HSN & hallmark branding")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        byte[] pdfBytes = invoiceService.generateInvoicePdf(tenantId, id);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"invoice_" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/{id}/credit-notes")
    @Operation(summary = "Issue credit note / return voucher for an invoice")
    public ResponseEntity<ApiResponse<CreditNoteDto>> createCreditNote(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCreditNoteRequest request
    ) {
        UUID tenantId = TenantContext.getTenantId();
        CreditNoteDto dto = invoiceService.createCreditNote(tenantId, id, request, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto));
    }
}

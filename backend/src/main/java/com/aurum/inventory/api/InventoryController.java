package com.aurum.inventory.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.api.PageResponse;
import com.aurum.common.context.TenantContext;
import com.aurum.inventory.api.InventoryDtos.*;
import com.aurum.inventory.service.GiftService;
import com.aurum.inventory.service.InventoryService;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Inventory & Gifts", description = "Physical stock items, tag barcode printing and gift inventory")
public class InventoryController {

    private final InventoryService inventoryService;
    private final GiftService giftService;

    // --- Stock Items Endpoints ---

    @PostMapping("/inventory/stock-items")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'INVENTORY_MANAGER')")
    @Operation(summary = "Inward new tagged jewellery stock item")
    public ResponseEntity<ApiResponse<StockItemDto>> createStockItem(@Valid @RequestBody CreateStockItemRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        StockItemDto dto = inventoryService.createStockItem(tenantId, request, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto));
    }

    @GetMapping("/inventory/stock-items")
    @Operation(summary = "List showroom stock items with optional status filter")
    public ResponseEntity<ApiResponse<PageResponse<StockItemDto>>> listStockItems(
            @RequestParam(required = false) String status,
            @PageableDefault(size = 50) Pageable pageable
    ) {
        UUID tenantId = TenantContext.getTenantId();
        var page = inventoryService.listStockItems(tenantId, status, pageable);
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(page)));
    }

    @GetMapping("/inventory/stock-items/scan")
    @Operation(summary = "Counter tag scanner: fetch item details by Tag No or HUID")
    public ResponseEntity<ApiResponse<StockItemDto>> scanTag(@RequestParam String tag) {
        UUID tenantId = TenantContext.getTenantId();
        StockItemDto dto = inventoryService.getStockItemByTag(tenantId, tag);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/inventory/stock-items/{id}/movements")
    @Operation(summary = "Audit movements for a specific stock item")
    public ResponseEntity<ApiResponse<List<StockMovementDto>>> getStockMovements(@PathVariable UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        List<StockMovementDto> movements = inventoryService.getStockMovements(tenantId, id);
        return ResponseEntity.ok(ApiResponse.ok(movements));
    }

    @PostMapping("/inventory/tags/print-pdf")
    @Operation(summary = "Generate printable PDF barcode labels for selected stock items")
    public ResponseEntity<byte[]> printTagBarcodes(@RequestBody(required = false) TagPrintRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        List<UUID> ids = request != null ? request.stockItemIds() : null;
        byte[] pdfBytes = inventoryService.generateTagBarcodePdf(tenantId, ids);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"jewellery_tags_" + tenantId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    // --- Gift Inventory Endpoints ---

    @PostMapping("/gifts/items")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    @Operation(summary = "Create gift item master")
    public ResponseEntity<ApiResponse<GiftItemDto>> createGiftItem(@Valid @RequestBody CreateGiftItemRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        GiftItemDto dto = giftService.createGiftItem(tenantId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto));
    }

    @GetMapping("/gifts/items")
    @Operation(summary = "List active gift items and stock levels")
    public ResponseEntity<ApiResponse<List<GiftItemDto>>> listGiftItems() {
        UUID tenantId = TenantContext.getTenantId();
        List<GiftItemDto> items = giftService.listGiftItems(tenantId);
        return ResponseEntity.ok(ApiResponse.ok(items));
    }

    @PostMapping("/gifts/issue")
    @Operation(summary = "Issue gift to customer (scheme maturity, referral, festival)")
    public ResponseEntity<ApiResponse<GiftIssueDto>> issueGift(@Valid @RequestBody IssueGiftRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        GiftIssueDto dto = giftService.issueGift(tenantId, request, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto));
    }

    @GetMapping("/gifts/issues")
    @Operation(summary = "List gift disbursement history")
    public ResponseEntity<ApiResponse<PageResponse<GiftIssueDto>>> listGiftIssues(@PageableDefault(size = 30) Pageable pageable) {
        UUID tenantId = TenantContext.getTenantId();
        var page = giftService.listGiftIssues(tenantId, pageable);
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(page)));
    }

    @GetMapping("/gifts/issues/{id}/receipt-pdf")
    @Operation(summary = "Download official gift issue acknowledgement receipt PDF")
    public ResponseEntity<byte[]> downloadGiftReceipt(@PathVariable UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        byte[] pdfBytes = giftService.generateGiftReceiptPdf(tenantId, id);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"gift_receipt_" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}

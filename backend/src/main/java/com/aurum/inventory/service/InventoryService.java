package com.aurum.inventory.service;

import com.aurum.catalog.domain.Product;
import com.aurum.catalog.repo.ProductRepository;
import org.springframework.web.server.ResponseStatusException;
import com.aurum.inventory.api.InventoryDtos.*;
import com.aurum.inventory.domain.StockItem;
import com.aurum.inventory.domain.StockMovement;
import com.aurum.inventory.repo.StockItemRepository;
import com.aurum.inventory.repo.StockMovementRepository;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final StockItemRepository stockItemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ProductRepository productRepository;
    private final TenantRepository tenantRepository;

    @Transactional
    public StockItemDto createStockItem(UUID tenantId, CreateStockItemRequest request, UUID staffId) {
        if (stockItemRepository.existsByTenantIdAndTagNo(tenantId, request.tagNo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tag number '" + request.tagNo() + "' already exists for this tenant");
        }

        Product product = null;
        if (request.productId() != null) {
            product = productRepository.findById(request.productId()).orElse(null);
        }

        StockItem item = StockItem.builder()
                .tenantId(tenantId)
                .branchId(request.branchId())
                .product(product)
                .tagNo(request.tagNo().toUpperCase())
                .rfidEpc(request.rfidEpc())
                .huid(request.huid() != null ? request.huid().toUpperCase() : null)
                .metal(request.metal().toUpperCase())
                .purity(request.purity())
                .grossWeightGrams(request.grossWeightGrams())
                .stoneWeightGrams(request.stoneWeightGrams() != null ? request.stoneWeightGrams() : BigDecimal.ZERO)
                .netWeightGrams(request.netWeightGrams())
                .stonePricePaise(request.stonePricePaise() != null ? request.stonePricePaise() : 0L)
                .makingChargeType(request.makingChargeType() != null ? request.makingChargeType() : "PERCENTAGE")
                .makingChargeValue(request.makingChargeValue() != null ? request.makingChargeValue() : new BigDecimal("12.00"))
                .costPricePaise(request.costPricePaise() != null ? request.costPricePaise() : 0L)
                .locationCounter(request.locationCounter() != null ? request.locationCounter() : "MAIN_COUNTER")
                .status("IN_STOCK")
                .build();

        item = stockItemRepository.save(item);

        // Record append-only stock movement
        stockMovementRepository.save(StockMovement.builder()
                .tenantId(tenantId)
                .stockItemId(item.getId())
                .branchId(item.getBranchId())
                .movementType("PURCHASE_INWARD")
                .netWeightGrams(item.getNetWeightGrams())
                .quantity(1)
                .referenceType("MANUAL")
                .remarks("Tagged inventory inward: " + item.getTagNo())
                .createdBy(staffId)
                .build());

        return mapToDto(item);
    }

    @Transactional(readOnly = true)
    public StockItemDto getStockItemByTag(UUID tenantId, String tagOrHuid) {
        String clean = tagOrHuid.trim().toUpperCase();
        StockItem item = stockItemRepository.findByTenantIdAndTagNo(tenantId, clean)
                .or(() -> stockItemRepository.findByTenantIdAndHuid(tenantId, clean))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock item with Tag / HUID '" + tagOrHuid + "' not found"));

        return mapToDto(item);
    }

    @Transactional(readOnly = true)
    public Page<StockItemDto> listStockItems(UUID tenantId, String status, Pageable pageable) {
        Page<StockItem> page = (status != null && !status.isBlank() && !status.equalsIgnoreCase("ALL"))
                ? stockItemRepository.findByTenantIdAndStatus(tenantId, status.toUpperCase(), pageable)
                : stockItemRepository.findByTenantId(tenantId, pageable);

        return page.map(this::mapToDto);
    }

    @Transactional(readOnly = true)
    public List<StockMovementDto> getStockMovements(UUID tenantId, UUID stockItemId) {
        return stockMovementRepository.findByTenantIdAndStockItemIdOrderByCreatedAtDesc(tenantId, stockItemId)
                .stream()
                .map(m -> StockMovementDto.builder()
                        .id(m.getId())
                        .stockItemId(m.getStockItemId())
                        .movementType(m.getMovementType())
                        .netWeightGrams(m.getNetWeightGrams())
                        .quantity(m.getQuantity())
                        .referenceType(m.getReferenceType())
                        .referenceId(m.getReferenceId())
                        .remarks(m.getRemarks())
                        .createdAt(m.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional
    public StockItemDto updateLocation(UUID tenantId, UUID stockItemId, String newLocation) {
        StockItem item = stockItemRepository.findById(stockItemId)
                .filter(s -> s.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock item not found"));

        item.setLocationCounter(newLocation);
        return mapToDto(stockItemRepository.save(item));
    }

    /**
     * Generates a printable PDF of jewellery tags with barcodes, HUID, and weights.
     */
    @Transactional(readOnly = true)
    public byte[] generateTagBarcodePdf(UUID tenantId, List<UUID> stockItemIds) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));

        List<StockItem> items = (stockItemIds != null && !stockItemIds.isEmpty())
                ? stockItemRepository.findAllById(stockItemIds).stream().filter(i -> i.getTenantId().equals(tenantId)).toList()
                : stockItemRepository.findByTenantIdAndStatus(tenantId, "IN_STOCK");

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 20, 20, 20, 20);
            PdfWriter.getInstance(document, out);
            document.open();

            Font shopFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, java.awt.Color.BLACK);
            Font textFont = FontFactory.getFont(FontFactory.HELVETICA, 7, java.awt.Color.DARK_GRAY);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7, java.awt.Color.BLACK);

            document.add(new Paragraph(tenant.getName() + " - Jewellery Barcode Labels", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
            document.add(new Paragraph("Standard Jewellery Tag Barbell Labels (50mm x 12mm)\n\n", textFont));

            PdfPTable table = new PdfPTable(3); // 3 columns on A4 page
            table.setWidthPercentage(100);
            table.setSpacingBefore(10f);

            Code128Writer barcodeWriter = new Code128Writer();

            for (StockItem item : items) {
                PdfPCell cell = new PdfPCell();
                cell.setPadding(8);
                cell.setBorderWidth(0.5f);
                cell.setBorderColor(new java.awt.Color(200, 200, 200));

                cell.addElement(new Paragraph(tenant.getName().toUpperCase(), shopFont));
                cell.addElement(new Paragraph("TAG: " + item.getTagNo() + " | " + item.getMetal() + " " + item.getPurity(), boldFont));
                cell.addElement(new Paragraph("Net Wt: " + item.getNetWeightGrams() + "g | Gr: " + item.getGrossWeightGrams() + "g", textFont));

                if (item.getHuid() != null && !item.getHuid().isBlank()) {
                    cell.addElement(new Paragraph("BIS Hallmark HUID: " + item.getHuid(), boldFont));
                }

                // Generate 1D Code128 Barcode Image
                try {
                    BitMatrix bitMatrix = barcodeWriter.encode(item.getTagNo(), BarcodeFormat.CODE_128, 160, 35);
                    BufferedImage barcodeImage = MatrixToImageWriter.toBufferedImage(bitMatrix);
                    ByteArrayOutputStream imgStream = new ByteArrayOutputStream();
                    ImageIO.write(barcodeImage, "PNG", imgStream);
                    Image pdfImage = Image.getInstance(imgStream.toByteArray());
                    pdfImage.scalePercent(80);
                    cell.addElement(pdfImage);
                } catch (Exception ex) {
                    log.warn("Could not generate barcode image for tag: {}", item.getTagNo(), ex);
                }

                table.addCell(cell);
            }

            // Fill empty cells if not a multiple of 3
            int remainder = items.size() % 3;
            if (remainder != 0) {
                for (int i = 0; i < (3 - remainder); i++) {
                    PdfPCell empty = new PdfPCell();
                    empty.setBorder(Rectangle.NO_BORDER);
                    table.addCell(empty);
                }
            }

            document.add(table);
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate tag barcode PDF", e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate tag barcode PDF: " + e.getMessage());
        }
    }

    private StockItemDto mapToDto(StockItem item) {
        return StockItemDto.builder()
                .id(item.getId())
                .branchId(item.getBranchId())
                .productId(item.getProduct() != null ? item.getProduct().getId() : null)
                .productName(item.getProduct() != null ? item.getProduct().getName() : null)
                .tagNo(item.getTagNo())
                .rfidEpc(item.getRfidEpc())
                .huid(item.getHuid())
                .metal(item.getMetal())
                .purity(item.getPurity())
                .grossWeightGrams(item.getGrossWeightGrams())
                .stoneWeightGrams(item.getStoneWeightGrams())
                .netWeightGrams(item.getNetWeightGrams())
                .stonePricePaise(item.getStonePricePaise())
                .makingChargeType(item.getMakingChargeType())
                .makingChargeValue(item.getMakingChargeValue())
                .costPricePaise(item.getCostPricePaise())
                .locationCounter(item.getLocationCounter())
                .status(item.getStatus())
                .createdAt(item.getCreatedAt())
                .build();
    }
}

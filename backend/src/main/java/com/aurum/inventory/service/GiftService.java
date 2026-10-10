package com.aurum.inventory.service;

import org.springframework.web.server.ResponseStatusException;
import com.aurum.inventory.api.InventoryDtos.*;
import com.aurum.inventory.domain.GiftItem;
import com.aurum.inventory.domain.GiftIssue;
import com.aurum.inventory.repo.GiftItemRepository;
import com.aurum.inventory.repo.GiftIssueRepository;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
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

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GiftService {

    private static final Logger log = LoggerFactory.getLogger(GiftService.class);

    private final GiftItemRepository giftItemRepository;
    private final GiftIssueRepository giftIssueRepository;
    private final TenantRepository tenantRepository;

    @Transactional
    public GiftItemDto createGiftItem(UUID tenantId, CreateGiftItemRequest request) {
        if (giftItemRepository.existsByTenantIdAndGiftCode(tenantId, request.giftCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Gift code '" + request.giftCode() + "' already exists");
        }

        GiftItem item = GiftItem.builder()
                .tenantId(tenantId)
                .giftCode(request.giftCode().toUpperCase())
                .name(request.name())
                .costPaise(request.costPaise() != null ? request.costPaise() : 0L)
                .stockQuantity(request.stockQuantity() != null ? request.stockQuantity() : 0)
                .reorderLevel(request.reorderLevel() != null ? request.reorderLevel() : 5)
                .description(request.description())
                .active(true)
                .build();

        return mapToDto(giftItemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<GiftItemDto> listGiftItems(UUID tenantId) {
        return giftItemRepository.findByTenantIdAndActiveTrue(tenantId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Transactional
    public GiftIssueDto issueGift(UUID tenantId, IssueGiftRequest request, UUID staffId) {
        GiftItem gift = giftItemRepository.findById(request.giftItemId())
                .filter(g -> g.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Gift item not found"));

        int qty = (request.quantity() != null && request.quantity() > 0) ? request.quantity() : 1;

        if (gift.getStockQuantity() < qty) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient gift inventory. Available: " + gift.getStockQuantity() + ", Requested: " + qty);
        }

        // Decrement gift stock
        gift.setStockQuantity(gift.getStockQuantity() - qty);
        giftItemRepository.save(gift);

        String receiptNo = "GIFT-REC-" + System.currentTimeMillis() % 1000000;

        GiftIssue issue = GiftIssue.builder()
                .tenantId(tenantId)
                .giftItem(gift)
                .receiptNo(receiptNo)
                .customerId(request.customerId())
                .recipientName(request.recipientName())
                .recipientPhone(request.recipientPhone())
                .staffId(staffId)
                .reason(request.reason().toUpperCase())
                .quantity(qty)
                .notes(request.notes())
                .build();

        issue = giftIssueRepository.save(issue);
        return mapIssueToDto(issue);
    }

    @Transactional(readOnly = true)
    public Page<GiftIssueDto> listGiftIssues(UUID tenantId, Pageable pageable) {
        return giftIssueRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable)
                .map(this::mapIssueToDto);
    }

    /**
     * Generates a printable Gift Issue Voucher / Receipt PDF with customer signature line.
     */
    @Transactional(readOnly = true)
    public byte[] generateGiftReceiptPdf(UUID tenantId, UUID issueId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));

        GiftIssue issue = giftIssueRepository.findById(issueId)
                .filter(i -> i.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Gift issue record not found"));

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A5, 30, 30, 30, 30);
            PdfWriter.getInstance(document, out);
            document.open();

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, java.awt.Color.BLACK);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new java.awt.Color(180, 130, 20));
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, java.awt.Color.BLACK);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10, java.awt.Color.DARK_GRAY);

            Paragraph pHeader = new Paragraph(tenant.getName().toUpperCase(), headerFont);
            pHeader.setAlignment(Element.ALIGN_CENTER);
            document.add(pHeader);

            Paragraph pSub = new Paragraph("OFFICIAL GIFT / REWARD ACKNOWLEDGEMENT RECEIPT\n\n", titleFont);
            pSub.setAlignment(Element.ALIGN_CENTER);
            document.add(pSub);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setSpacingBefore(10f);

            addTableRow(table, "Receipt Number:", issue.getReceiptNo(), boldFont, normalFont);
            addTableRow(table, "Issue Date:", issue.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy hh:mm a")), boldFont, normalFont);
            addTableRow(table, "Recipient Name:", issue.getRecipientName(), boldFont, normalFont);
            addTableRow(table, "Phone:", issue.getRecipientPhone() != null ? issue.getRecipientPhone() : "-", boldFont, normalFont);
            addTableRow(table, "Occasion / Reason:", issue.getReason(), boldFont, normalFont);
            addTableRow(table, "Gift Description:", issue.getGiftItem().getName(), boldFont, normalFont);
            addTableRow(table, "Quantity Issued:", String.valueOf(issue.getQuantity()), boldFont, normalFont);
            if (issue.getNotes() != null && !issue.getNotes().isBlank()) {
                addTableRow(table, "Remarks:", issue.getNotes(), boldFont, normalFont);
            }

            document.add(table);

            Paragraph pSign = new Paragraph("\n\n\n______________________                    ______________________\nCustomer Signature                         Authorized Store Staff", boldFont);
            pSign.setAlignment(Element.ALIGN_CENTER);
            document.add(pSign);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate gift receipt PDF", e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate gift receipt PDF: " + e.getMessage());
        }
    }

    private void addTableRow(PdfPTable table, String label, String value, Font boldFont, Font normalFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, boldFont));
        c1.setBorder(Rectangle.NO_BORDER);
        c1.setPadding(4f);
        PdfPCell c2 = new PdfPCell(new Phrase(value, normalFont));
        c2.setBorder(Rectangle.NO_BORDER);
        c2.setPadding(4f);
        table.addCell(c1);
        table.addCell(c2);
    }

    private GiftItemDto mapToDto(GiftItem item) {
        return GiftItemDto.builder()
                .id(item.getId())
                .giftCode(item.getGiftCode())
                .name(item.getName())
                .costPaise(item.getCostPaise())
                .stockQuantity(item.getStockQuantity())
                .reorderLevel(item.getReorderLevel())
                .description(item.getDescription())
                .active(item.getActive())
                .isLowStock(item.getStockQuantity() <= item.getReorderLevel())
                .build();
    }

    private GiftIssueDto mapIssueToDto(GiftIssue issue) {
        return GiftIssueDto.builder()
                .id(issue.getId())
                .giftItemId(issue.getGiftItem().getId())
                .giftName(issue.getGiftItem().getName())
                .giftCode(issue.getGiftItem().getGiftCode())
                .receiptNo(issue.getReceiptNo())
                .customerId(issue.getCustomerId())
                .recipientName(issue.getRecipientName())
                .recipientPhone(issue.getRecipientPhone())
                .reason(issue.getReason())
                .quantity(issue.getQuantity())
                .notes(issue.getNotes())
                .createdAt(issue.getCreatedAt())
                .build();
    }
}

package com.aurum.invoice.service;

import com.aurum.staff.domain.Branch;
import com.aurum.staff.repo.BranchRepository;
import org.springframework.web.server.ResponseStatusException;
import com.aurum.inventory.domain.StockItem;
import com.aurum.inventory.domain.StockMovement;
import com.aurum.inventory.repo.StockItemRepository;
import com.aurum.inventory.repo.StockMovementRepository;
import com.aurum.invoice.api.InvoiceDtos.*;
import com.aurum.invoice.domain.*;
import com.aurum.invoice.repo.*;
import com.aurum.scheme.domain.RedemptionVoucher;
import com.aurum.scheme.repo.RedemptionVoucherRepository;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private static final Logger log = LoggerFactory.getLogger(InvoiceService.class);

    private final InvoiceRepository invoiceRepository;
    private final InvoiceSequenceRepository sequenceRepository;
    private final CreditNoteRepository creditNoteRepository;
    private final StockItemRepository stockItemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final RedemptionVoucherRepository voucherRepository;
    private final TenantRepository tenantRepository;
    private final BranchRepository branchRepository;

    @Transactional
    public InvoiceDto createInvoice(UUID tenantId, CreateInvoiceRequest request, UUID staffId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));

        Branch branch = null;
        if (request.branchId() != null) {
            branch = branchRepository.findById(request.branchId()).orElse(null);
        }
        if (branch == null) {
            branch = branchRepository.findByTenantId(tenantId).stream().findFirst().orElse(null);
        }

        LocalDate today = LocalDate.now();
        String financialYear = calculateFinancialYear(today);
        String branchCode = (branch != null && branch.getCode() != null) ? branch.getCode().toUpperCase() : "MAIN";

        // 1. Acquire gap-free sequential invoice number with pessimistic lock
        String invoiceNumber = generateGapFreeNumber(tenantId, branch != null ? branch.getId() : UUID.randomUUID(), financialYear, "TAX_INVOICE", branchCode);

        // 2. GST State Determinations (Tamil Nadu = '33' by default)
        String storeState = "33";
        String customerState = (request.customerStateCode() != null && !request.customerStateCode().isBlank())
                ? request.customerStateCode()
                : "33";
        boolean isInterstate = !storeState.equals(customerState);

        BigDecimal cgstRate = isInterstate ? BigDecimal.ZERO : new BigDecimal("1.50");
        BigDecimal sgstRate = isInterstate ? BigDecimal.ZERO : new BigDecimal("1.50");
        BigDecimal igstRate = isInterstate ? new BigDecimal("3.00") : BigDecimal.ZERO;

        Invoice invoice = Invoice.builder()
                .tenantId(tenantId)
                .branchId(branch != null ? branch.getId() : null)
                .invoiceNumber(invoiceNumber)
                .invoiceDate(today)
                .financialYear(financialYear)
                .customerId(request.customerId())
                .customerName(request.customerName())
                .customerPhone(request.customerPhone())
                .customerAddress(request.customerAddress())
                .customerStateCode(customerState)
                .customerGstin(request.customerGstin())
                .storeStateCode(storeState)
                .isInterstate(isInterstate)
                .cgstRatePercent(cgstRate)
                .sgstRatePercent(sgstRate)
                .igstRatePercent(igstRate)
                .discountPaise(request.discountPaise() != null ? request.discountPaise() : 0L)
                .loyaltyDiscountPaise(request.loyaltyDiscountPaise() != null ? request.loyaltyDiscountPaise() : 0L)
                .status("GENERATED")
                .createdBy(staffId)
                .build();

        // 3. Process Line Items & Link Stock
        long totalGrossMetalPaise = 0L;
        long totalMakingChargesPaise = 0L;
        long totalStonePricePaise = 0L;
        long totalTaxablePaise = 0L;
        long totalGstPaise = 0L;

        List<InvoiceItem> items = new ArrayList<>();
        for (CreateInvoiceItemRequest itemReq : request.items()) {
            StockItem stockItem = null;
            if (itemReq.stockItemId() != null) {
                stockItem = stockItemRepository.findById(itemReq.stockItemId())
                        .filter(s -> s.getTenantId().equals(tenantId))
                        .orElse(null);
            } else if (itemReq.tagNo() != null) {
                stockItem = stockItemRepository.findByTenantIdAndTagNo(tenantId, itemReq.tagNo().toUpperCase())
                        .orElse(null);
            }

            // If unique stock item found, mark as SOLD
            if (stockItem != null) {
                stockItem.setStatus("SOLD");
                stockItemRepository.save(stockItem);

                // Append-only stock movement
                stockMovementRepository.save(StockMovement.builder()
                        .tenantId(tenantId)
                        .stockItemId(stockItem.getId())
                        .branchId(branch != null ? branch.getId() : null)
                        .movementType("SALE_OUTWARD")
                        .netWeightGrams(stockItem.getNetWeightGrams())
                        .quantity(1)
                        .referenceType("INVOICE")
                        .referenceId(invoice.getId())
                        .remarks("Billed on invoice: " + invoiceNumber)
                        .createdBy(staffId)
                        .build());
            }

            BigDecimal netWeight = itemReq.netWeightGrams() != null
                    ? itemReq.netWeightGrams()
                    : (stockItem != null ? stockItem.getNetWeightGrams() : BigDecimal.TEN);
            BigDecimal grossWeight = itemReq.grossWeightGrams() != null
                    ? itemReq.grossWeightGrams()
                    : (stockItem != null ? stockItem.getGrossWeightGrams() : netWeight);
            String metal = itemReq.metal() != null ? itemReq.metal() : (stockItem != null ? stockItem.getMetal() : "GOLD");
            String purity = itemReq.purity() != null ? itemReq.purity() : (stockItem != null ? stockItem.getPurity() : "22K");

            long ratePaise = itemReq.ratePaisePerGram() != null ? itemReq.ratePaisePerGram() : 715000L;
            long metalValuePaise = netWeight.multiply(BigDecimal.valueOf(ratePaise)).setScale(0, RoundingMode.HALF_UP).longValue();
            long makingChargePaise = itemReq.makingChargePaise() != null ? itemReq.makingChargePaise() : 0L;
            long stonePricePaise = itemReq.stonePricePaise() != null ? itemReq.stonePricePaise() : 0L;

            long taxableItemPaise = metalValuePaise + makingChargePaise + stonePricePaise;
            long lineGstPaise = (long) Math.round(taxableItemPaise * 0.03); // 3% GST
            long totalItemPaise = taxableItemPaise + lineGstPaise;

            totalGrossMetalPaise += metalValuePaise;
            totalMakingChargesPaise += makingChargePaise;
            totalStonePricePaise += stonePricePaise;
            totalTaxablePaise += taxableItemPaise;
            totalGstPaise += lineGstPaise;

            InvoiceItem invItem = InvoiceItem.builder()
                    .tenantId(tenantId)
                    .invoice(invoice)
                    .stockItem(stockItem)
                    .itemDescription(itemReq.itemDescription() != null ? itemReq.itemDescription() : "Gold Jewellery")
                    .hsnCode(itemReq.hsnCode() != null ? itemReq.hsnCode() : "7113")
                    .tagNo(stockItem != null ? stockItem.getTagNo() : itemReq.tagNo())
                    .huid(stockItem != null ? stockItem.getHuid() : null)
                    .metal(metal)
                    .purity(purity)
                    .grossWeightGrams(grossWeight)
                    .netWeightGrams(netWeight)
                    .ratePaisePerGram(ratePaise)
                    .metalValuePaise(metalValuePaise)
                    .makingChargePaise(makingChargePaise)
                    .stonePricePaise(stonePricePaise)
                    .taxableValuePaise(taxableItemPaise)
                    .gstRatePercent(new BigDecimal("3.00"))
                    .gstPaise(lineGstPaise)
                    .totalItemPaise(totalItemPaise)
                    .build();

            items.add(invItem);
        }
        invoice.setItems(items);

        // 4. Old Gold Exchange Items
        long totalOldGoldValuationPaise = 0L;
        List<InvoiceOldGoldItem> oldGoldEntities = new ArrayList<>();
        if (request.oldGoldItems() != null) {
            for (CreateOldGoldExchangeRequest ogReq : request.oldGoldItems()) {
                BigDecimal grossWt = ogReq.grossWeightGrams();
                BigDecimal meltLoss = ogReq.meltingLossPercent() != null ? ogReq.meltingLossPercent() : new BigDecimal("2.00");
                BigDecimal factor = BigDecimal.ONE.subtract(meltLoss.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
                BigDecimal netPureWt = grossWt.multiply(factor).setScale(3, RoundingMode.HALF_UP);
                long buyRate = ogReq.buyRatePaisePerGram() != null ? ogReq.buyRatePaisePerGram() : 680000L;
                long valuationPaise = netPureWt.multiply(BigDecimal.valueOf(buyRate)).setScale(0, RoundingMode.HALF_UP).longValue();

                totalOldGoldValuationPaise += valuationPaise;

                InvoiceOldGoldItem og = InvoiceOldGoldItem.builder()
                        .tenantId(tenantId)
                        .invoice(invoice)
                        .itemDescription(ogReq.itemDescription() != null ? ogReq.itemDescription() : "Customer Old Gold")
                        .grossWeightGrams(grossWt)
                        .purityAssessed(ogReq.purityAssessed() != null ? ogReq.purityAssessed() : "22K")
                        .meltingLossPercent(meltLoss)
                        .netPureWeightGrams(netPureWt)
                        .buyRatePaisePerGram(buyRate)
                        .exchangeValuePaise(valuationPaise)
                        .remarks(ogReq.remarks())
                        .build();

                oldGoldEntities.add(og);
            }
        }
        invoice.setOldGoldItems(oldGoldEntities);
        invoice.setOldGoldExchangeValuePaise(totalOldGoldValuationPaise);

        // 5. Scheme Voucher Redemption
        long voucherDiscountPaise = 0L;
        if (request.redemptionVoucherCode() != null && !request.redemptionVoucherCode().isBlank()) {
            RedemptionVoucher voucher = voucherRepository.findByTenantIdAndVoucherCode(tenantId, request.redemptionVoucherCode().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Savings scheme voucher '" + request.redemptionVoucherCode() + "' not found"));

            if (!"ACTIVE".equalsIgnoreCase(voucher.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Voucher is not ACTIVE (status: " + voucher.getStatus() + ")");
            }

            voucherDiscountPaise = voucher.getVoucherAmountPaise();
            voucher.setStatus("CONSUMED");
            voucher.setConsumedAt(OffsetDateTime.now());
            if (branch != null) voucher.setConsumedAtBranchId(branch.getId());
            voucher.setConsumedByStaffId(staffId);
            voucherRepository.save(voucher);

            invoice.setSchemeVoucherCode(voucher.getVoucherCode());
            invoice.setSchemeVoucherRedemptionPaise(voucherDiscountPaise);
        }

        // 6. Taxable and Final Totals Calculation
        long discount = invoice.getDiscountPaise();
        long taxableAmount = Math.max(0L, totalTaxablePaise - discount);
        invoice.setGrossMetalValuePaise(totalGrossMetalPaise);
        invoice.setTotalMakingChargesPaise(totalMakingChargesPaise);
        invoice.setTotalStoneValuePaise(totalStonePricePaise);
        invoice.setTaxableAmountPaise(taxableAmount);

        long cgstPaise = isInterstate ? 0L : Math.round(taxableAmount * 0.015);
        long sgstPaise = isInterstate ? 0L : Math.round(taxableAmount * 0.015);
        long igstPaise = isInterstate ? Math.round(taxableAmount * 0.03) : 0L;
        long totalGst = cgstPaise + sgstPaise + igstPaise;

        invoice.setCgstPaise(cgstPaise);
        invoice.setSgstPaise(sgstPaise);
        invoice.setIgstPaise(igstPaise);
        invoice.setTotalGstPaise(totalGst);

        long grossInvoiceTotal = taxableAmount + totalGst;
        long netAmountBeforeExchange = grossInvoiceTotal;
        long deductions = totalOldGoldValuationPaise + voucherDiscountPaise + invoice.getLoyaltyDiscountPaise();
        long finalNetPaidPaise = Math.max(0L, netAmountBeforeExchange - deductions);

        invoice.setNetInvoiceAmountPaise(grossInvoiceTotal);
        invoice.setFinalCashCardUpiPaidPaise(finalNetPaidPaise);

        // 7. Split Payments Recording
        List<InvoicePayment> paymentList = new ArrayList<>();
        if (request.payments() != null && !request.payments().isEmpty()) {
            for (CreateInvoicePaymentRequest pReq : request.payments()) {
                paymentList.add(InvoicePayment.builder()
                        .tenantId(tenantId)
                        .invoice(invoice)
                        .paymentMode(pReq.paymentMode().toUpperCase())
                        .amountPaise(pReq.amountPaise())
                        .transactionReference(pReq.transactionReference())
                        .build());
            }
        } else {
            // Default record as single CASH/ONLINE payment
            if (finalNetPaidPaise > 0) {
                paymentList.add(InvoicePayment.builder()
                        .tenantId(tenantId)
                        .invoice(invoice)
                        .paymentMode("CASH")
                        .amountPaise(finalNetPaidPaise)
                        .transactionReference("COUNTER-PAID")
                        .build());
            }
        }
        invoice.setPayments(paymentList);

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Successfully generated tax invoice {} for tenant {}", invoiceNumber, tenantId);
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public InvoiceDto getInvoice(UUID tenantId, UUID invoiceId) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .filter(i -> i.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));

        return mapToDto(invoice);
    }

    @Transactional(readOnly = true)
    public Page<InvoiceDto> listInvoices(UUID tenantId, Pageable pageable) {
        return invoiceRepository.findByTenantId(tenantId, pageable).map(this::mapToDto);
    }

    @Transactional
    public CreditNoteDto createCreditNote(UUID tenantId, UUID originalInvoiceId, CreateCreditNoteRequest request, UUID staffId) {
        Invoice invoice = invoiceRepository.findById(originalInvoiceId)
                .filter(i -> i.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Original invoice not found"));

        String financialYear = calculateFinancialYear(LocalDate.now());
        String branchCode = "MAIN";
        if (invoice.getBranchId() != null) {
            Branch b = branchRepository.findById(invoice.getBranchId()).orElse(null);
            if (b != null && b.getCode() != null) branchCode = b.getCode().toUpperCase();
        }

        String crnNumber = generateGapFreeNumber(tenantId, invoice.getBranchId() != null ? invoice.getBranchId() : UUID.randomUUID(), financialYear, "CREDIT_NOTE", branchCode);

        CreditNote note = CreditNote.builder()
                .tenantId(tenantId)
                .branchId(invoice.getBranchId())
                .creditNoteNumber(crnNumber)
                .originalInvoiceId(originalInvoiceId)
                .issueDate(LocalDate.now())
                .reason(request.reason().toUpperCase())
                .refundAmountPaise(request.refundAmountPaise() != null ? request.refundAmountPaise() : invoice.getNetInvoiceAmountPaise())
                .refundMode(request.refundMode() != null ? request.refundMode().toUpperCase() : "STORE_CREDIT_VOUCHER")
                .notes(request.notes())
                .status("ISSUED")
                .createdBy(staffId)
                .build();

        note = creditNoteRepository.save(note);
        return CreditNoteDto.builder()
                .id(note.getId())
                .creditNoteNumber(note.getCreditNoteNumber())
                .originalInvoiceId(note.getOriginalInvoiceId())
                .issueDate(note.getIssueDate())
                .reason(note.getReason())
                .refundAmountPaise(note.getRefundAmountPaise())
                .refundMode(note.getRefundMode())
                .notes(note.getNotes())
                .status(note.getStatus())
                .createdAt(note.getCreatedAt())
                .build();
    }

    /**
     * Generates an official GST Tax Invoice PDF via OpenPDF with HSN breakdown, HUID and terms.
     */
    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(UUID tenantId, UUID invoiceId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .filter(i -> i.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 25, 25, 25, 25);
            PdfWriter.getInstance(document, out);
            document.open();

            Font shopTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new java.awt.Color(160, 110, 15));
            Font subHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, java.awt.Color.BLACK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, java.awt.Color.BLACK);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 8, java.awt.Color.DARK_GRAY);

            // Store Header
            Paragraph pShop = new Paragraph(tenant.getName().toUpperCase(), shopTitleFont);
            pShop.setAlignment(Element.ALIGN_CENTER);
            document.add(pShop);

            Paragraph pSub = new Paragraph("CERTIFIED BIS HALLMARK JEWELLERY STORE\nTAX INVOICE (GST REGULATION COMPLIANT)\n\n", subHeaderFont);
            pSub.setAlignment(Element.ALIGN_CENTER);
            document.add(pSub);

            // Header Meta Table: Store vs Customer Info
            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);

            PdfPCell leftCell = new PdfPCell();
            leftCell.setBorder(Rectangle.BOX);
            leftCell.setPadding(6);
            leftCell.addElement(new Paragraph("INVOICE NO: " + invoice.getInvoiceNumber(), boldFont));
            leftCell.addElement(new Paragraph("DATE: " + invoice.getInvoiceDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), boldFont));
            leftCell.addElement(new Paragraph("FINANCIAL YEAR: " + invoice.getFinancialYear(), normalFont));
            leftCell.addElement(new Paragraph("STATE CODE: " + invoice.getStoreStateCode() + " (Tamil Nadu)", normalFont));
            leftCell.addElement(new Paragraph("REVERSE CHARGE: No", normalFont));

            PdfPCell rightCell = new PdfPCell();
            rightCell.setBorder(Rectangle.BOX);
            rightCell.setPadding(6);
            rightCell.addElement(new Paragraph("BILLED TO / CUSTOMER DETAILS:", boldFont));
            rightCell.addElement(new Paragraph("Name: " + invoice.getCustomerName(), normalFont));
            rightCell.addElement(new Paragraph("Phone: " + invoice.getCustomerPhone(), normalFont));
            if (invoice.getCustomerAddress() != null) {
                rightCell.addElement(new Paragraph("Address: " + invoice.getCustomerAddress(), normalFont));
            }
            if (invoice.getCustomerGstin() != null) {
                rightCell.addElement(new Paragraph("GSTIN: " + invoice.getCustomerGstin(), boldFont));
            }
            rightCell.addElement(new Paragraph("Place of Supply: State Code " + invoice.getCustomerStateCode(), normalFont));

            metaTable.addCell(leftCell);
            metaTable.addCell(rightCell);
            document.add(metaTable);

            // Line Items Table
            PdfPTable itemTable = new PdfPTable(9);
            itemTable.setWidthPercentage(100);
            itemTable.setSpacingBefore(12f);
            itemTable.setWidths(new float[]{1.5f, 4f, 2f, 2f, 2f, 2.5f, 2.5f, 2.5f, 3f});

            addTableHeader(itemTable, "HSN", boldFont);
            addTableHeader(itemTable, "Description / Tag / HUID", boldFont);
            addTableHeader(itemTable, "Purity", boldFont);
            addTableHeader(itemTable, "Gr. Wt", boldFont);
            addTableHeader(itemTable, "Net Wt", boldFont);
            addTableHeader(itemTable, "Rate/g", boldFont);
            addTableHeader(itemTable, "Making", boldFont);
            addTableHeader(itemTable, "GST", boldFont);
            addTableHeader(itemTable, "Total (₹)", boldFont);

            for (InvoiceItem item : invoice.getItems()) {
                itemTable.addCell(new Phrase(item.getHsnCode(), normalFont));
                String desc = item.getItemDescription() + (item.getTagNo() != null ? "\n[" + item.getTagNo() + "]" : "") + (item.getHuid() != null ? " HUID:" + item.getHuid() : "");
                itemTable.addCell(new Phrase(desc, normalFont));
                itemTable.addCell(new Phrase(item.getPurity(), normalFont));
                itemTable.addCell(new Phrase(item.getGrossWeightGrams() + "g", normalFont));
                itemTable.addCell(new Phrase(item.getNetWeightGrams() + "g", normalFont));
                itemTable.addCell(new Phrase("₹" + (item.getRatePaisePerGram() / 100), normalFont));
                itemTable.addCell(new Phrase("₹" + (item.getMakingChargePaise() / 100), normalFont));
                itemTable.addCell(new Phrase("₹" + (item.getGstPaise() / 100), normalFont));
                itemTable.addCell(new Phrase("₹" + (item.getTotalItemPaise() / 100), boldFont));
            }
            document.add(itemTable);

            // Old Gold Exchange Section (if applicable)
            if (invoice.getOldGoldItems() != null && !invoice.getOldGoldItems().isEmpty()) {
                document.add(new Paragraph("\nOLD GOLD EXCHANGE APPREISAL:", boldFont));
                PdfPTable ogTable = new PdfPTable(5);
                ogTable.setWidthPercentage(100);
                ogTable.setSpacingBefore(4f);
                addTableHeader(ogTable, "Description", boldFont);
                addTableHeader(ogTable, "Gross Wt", boldFont);
                addTableHeader(ogTable, "Melting Loss", boldFont);
                addTableHeader(ogTable, "Net Pure Wt", boldFont);
                addTableHeader(ogTable, "Valuation Credit (₹)", boldFont);

                for (InvoiceOldGoldItem og : invoice.getOldGoldItems()) {
                    ogTable.addCell(new Phrase(og.getItemDescription(), normalFont));
                    ogTable.addCell(new Phrase(og.getGrossWeightGrams() + "g", normalFont));
                    ogTable.addCell(new Phrase(og.getMeltingLossPercent() + "%", normalFont));
                    ogTable.addCell(new Phrase(og.getNetPureWeightGrams() + "g", normalFont));
                    ogTable.addCell(new Phrase("₹" + (og.getExchangeValuePaise() / 100), boldFont));
                }
                document.add(ogTable);
            }

            // Financial Summary & Tax Box
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(100);
            summaryTable.setSpacingBefore(12f);

            PdfPCell termsCell = new PdfPCell();
            termsCell.setBorder(Rectangle.BOX);
            termsCell.setPadding(6);
            termsCell.addElement(new Paragraph("TERMS & CONDITIONS:", boldFont));
            termsCell.addElement(new Paragraph("1. Certified 100% BIS Hallmark compliant with genuine HUID engraved.", normalFont));
            termsCell.addElement(new Paragraph("2. 100% lifetime buyback on gold weight at prevailing market rates.", normalFont));
            termsCell.addElement(new Paragraph("3. Discrepancies if any must be reported within 48 hours of invoice.", normalFont));

            PdfPCell calcCell = new PdfPCell();
            calcCell.setBorder(Rectangle.BOX);
            calcCell.setPadding(6);
            calcCell.addElement(new Paragraph("Taxable Value: ₹" + (invoice.getTaxableAmountPaise() / 100), normalFont));

            if (!invoice.getIsInterstate()) {
                calcCell.addElement(new Paragraph("CGST (" + invoice.getCgstRatePercent() + "%): ₹" + (invoice.getCgstPaise() / 100), normalFont));
                calcCell.addElement(new Paragraph("SGST (" + invoice.getSgstRatePercent() + "%): ₹" + (invoice.getSgstPaise() / 100), normalFont));
            } else {
                calcCell.addElement(new Paragraph("IGST (" + invoice.getIgstRatePercent() + "%): ₹" + (invoice.getIgstPaise() / 100), normalFont));
            }

            calcCell.addElement(new Paragraph("Gross Invoice Total: ₹" + (invoice.getNetInvoiceAmountPaise() / 100), boldFont));

            if (invoice.getOldGoldExchangeValuePaise() > 0) {
                calcCell.addElement(new Paragraph("Less: Old Gold Adjustment: -₹" + (invoice.getOldGoldExchangeValuePaise() / 100), normalFont));
            }
            if (invoice.getSchemeVoucherRedemptionPaise() > 0) {
                calcCell.addElement(new Paragraph("Less: Scheme Voucher (" + invoice.getSchemeVoucherCode() + "): -₹" + (invoice.getSchemeVoucherRedemptionPaise() / 100), normalFont));
            }
            calcCell.addElement(new Paragraph("NET CASH/CARD/UPI PAID: ₹" + (invoice.getFinalCashCardUpiPaidPaise() / 100), shopTitleFont));

            summaryTable.addCell(termsCell);
            summaryTable.addCell(calcCell);
            document.add(summaryTable);

            // Amount in words
            String inWords = convertRupeesToIndianWords(invoice.getFinalCashCardUpiPaidPaise() / 100);
            Paragraph pWords = new Paragraph("\nAmount in Words: INR " + inWords + " Only\n\n", boldFont);
            document.add(pWords);

            // Signatures
            Paragraph pSign = new Paragraph("\n___________________________                  ___________________________\nCustomer Signature                             Authorized Signatory for " + tenant.getName(), boldFont);
            pSign.setAlignment(Element.ALIGN_CENTER);
            document.add(pSign);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate invoice PDF", e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate invoice PDF: " + e.getMessage());
        }
    }

    private void addTableHeader(PdfPTable table, String header, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(header, font));
        c.setBackgroundColor(new java.awt.Color(245, 240, 225));
        c.setPadding(4f);
        table.addCell(c);
    }

    private String calculateFinancialYear(LocalDate date) {
        int year = date.getYear();
        if (date.getMonthValue() >= 4) {
            return year + "-" + String.valueOf(year + 1).substring(2);
        } else {
            return (year - 1) + "-" + String.valueOf(year).substring(2);
        }
    }

    private synchronized String generateGapFreeNumber(UUID tenantId, UUID branchId, String financialYear, String seqType, String branchCode) {
        InvoiceSequence seq = sequenceRepository.findByScopeWithLock(tenantId, branchId, financialYear, seqType)
                .orElseGet(() -> sequenceRepository.save(InvoiceSequence.builder()
                        .tenantId(tenantId)
                        .branchId(branchId)
                        .financialYear(financialYear)
                        .sequenceType(seqType)
                        .lastSequenceNumber(0L)
                        .build()));

        long next = seq.getLastSequenceNumber() + 1;
        seq.setLastSequenceNumber(next);
        sequenceRepository.save(seq);

        String prefix = seqType.equals("CREDIT_NOTE") ? "CRN" : "INV";
        return String.format("%s-%s-%s-%05d", prefix, branchCode, financialYear, next);
    }

    private String convertRupeesToIndianWords(long amount) {
        if (amount == 0) return "Zero";
        String[] units = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
                "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"};
        String[] tens = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};

        if (amount >= 10000000) {
            return convertRupeesToIndianWords(amount / 10000000) + " Crore " + convertRupeesToIndianWords(amount % 10000000);
        }
        if (amount >= 100000) {
            return convertRupeesToIndianWords(amount / 100000) + " Lakh " + convertRupeesToIndianWords(amount % 100000);
        }
        if (amount >= 1000) {
            return convertRupeesToIndianWords(amount / 1000) + " Thousand " + convertRupeesToIndianWords(amount % 1000);
        }
        if (amount >= 100) {
            return convertRupeesToIndianWords(amount / 100) + " Hundred " + convertRupeesToIndianWords(amount % 100);
        }
        if (amount >= 20) {
            return tens[(int) (amount / 10)] + " " + units[(int) (amount % 10)];
        }
        return units[(int) amount];
    }

    private InvoiceDto mapToDto(Invoice invoice) {
        List<InvoiceItemDto> itemDtos = (invoice.getItems() != null)
                ? invoice.getItems().stream().map(i -> InvoiceItemDto.builder()
                .id(i.getId())
                .stockItemId(i.getStockItem() != null ? i.getStockItem().getId() : null)
                .itemDescription(i.getItemDescription())
                .hsnCode(i.getHsnCode())
                .tagNo(i.getTagNo())
                .huid(i.getHuid())
                .metal(i.getMetal())
                .purity(i.getPurity())
                .grossWeightGrams(i.getGrossWeightGrams())
                .netWeightGrams(i.getNetWeightGrams())
                .ratePaisePerGram(i.getRatePaisePerGram())
                .metalValuePaise(i.getMetalValuePaise())
                .makingChargePaise(i.getMakingChargePaise())
                .stonePricePaise(i.getStonePricePaise())
                .taxableValuePaise(i.getTaxableValuePaise())
                .gstRatePercent(i.getGstRatePercent())
                .gstPaise(i.getGstPaise())
                .totalItemPaise(i.getTotalItemPaise())
                .build()).toList()
                : List.of();

        List<InvoiceOldGoldItemDto> ogDtos = (invoice.getOldGoldItems() != null)
                ? invoice.getOldGoldItems().stream().map(og -> InvoiceOldGoldItemDto.builder()
                .id(og.getId())
                .itemDescription(og.getItemDescription())
                .grossWeightGrams(og.getGrossWeightGrams())
                .purityAssessed(og.getPurityAssessed())
                .meltingLossPercent(og.getMeltingLossPercent())
                .netPureWeightGrams(og.getNetPureWeightGrams())
                .buyRatePaisePerGram(og.getBuyRatePaisePerGram())
                .exchangeValuePaise(og.getExchangeValuePaise())
                .remarks(og.getRemarks())
                .build()).toList()
                : List.of();

        List<InvoicePaymentDto> paymentDtos = (invoice.getPayments() != null)
                ? invoice.getPayments().stream().map(p -> InvoicePaymentDto.builder()
                .id(p.getId())
                .paymentMode(p.getPaymentMode())
                .amountPaise(p.getAmountPaise())
                .transactionReference(p.getTransactionReference())
                .build()).toList()
                : List.of();

        return InvoiceDto.builder()
                .id(invoice.getId())
                .branchId(invoice.getBranchId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .invoiceDate(invoice.getInvoiceDate())
                .financialYear(invoice.getFinancialYear())
                .customerId(invoice.getCustomerId())
                .customerName(invoice.getCustomerName())
                .customerPhone(invoice.getCustomerPhone())
                .customerAddress(invoice.getCustomerAddress())
                .customerStateCode(invoice.getCustomerStateCode())
                .customerGstin(invoice.getCustomerGstin())
                .storeStateCode(invoice.getStoreStateCode())
                .isInterstate(invoice.getIsInterstate())
                .grossMetalValuePaise(invoice.getGrossMetalValuePaise())
                .totalMakingChargesPaise(invoice.getTotalMakingChargesPaise())
                .totalStoneValuePaise(invoice.getTotalStoneValuePaise())
                .discountPaise(invoice.getDiscountPaise())
                .taxableAmountPaise(invoice.getTaxableAmountPaise())
                .cgstRatePercent(invoice.getCgstRatePercent())
                .cgstPaise(invoice.getCgstPaise())
                .sgstRatePercent(invoice.getSgstRatePercent())
                .sgstPaise(invoice.getSgstPaise())
                .igstRatePercent(invoice.getIgstRatePercent())
                .igstPaise(invoice.getIgstPaise())
                .totalGstPaise(invoice.getTotalGstPaise())
                .roundOffPaise(invoice.getRoundOffPaise())
                .netInvoiceAmountPaise(invoice.getNetInvoiceAmountPaise())
                .oldGoldExchangeValuePaise(invoice.getOldGoldExchangeValuePaise())
                .schemeVoucherRedemptionPaise(invoice.getSchemeVoucherRedemptionPaise())
                .schemeVoucherCode(invoice.getSchemeVoucherCode())
                .loyaltyDiscountPaise(invoice.getLoyaltyDiscountPaise())
                .finalCashCardUpiPaidPaise(invoice.getFinalCashCardUpiPaidPaise())
                .status(invoice.getStatus())
                .items(itemDtos)
                .oldGoldItems(ogDtos)
                .payments(paymentDtos)
                .createdAt(invoice.getCreatedAt())
                .build();
    }
}

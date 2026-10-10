package com.aurum.scheme.service;

import com.aurum.scheme.api.SchemeDtos.ChitLedgerReportResponse;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
public class ChitPdfService {

    /**
     * Generate PDF statement for a chit account using OpenPDF.
     */
    public byte[] generateChitStatementPdf(ChitLedgerReportResponse report, String storeName) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 40, 40);
            PdfWriter.getInstance(document, out);
            document.open();

            // Store Header
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Font.NORMAL);
            Font subTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Font.NORMAL);
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Font.NORMAL);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Font.NORMAL);

            Paragraph header = new Paragraph(storeName != null ? storeName : "AURUM Jewellers", titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            document.add(header);

            Paragraph docTitle = new Paragraph("GOLD SAVINGS SCHEME PASSBOOK STATEMENT", subTitleFont);
            docTitle.setAlignment(Element.ALIGN_CENTER);
            docTitle.setSpacingAfter(15);
            document.add(docTitle);

            // Account Summary Table
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(100);
            summaryTable.setSpacingAfter(15);

            addSummaryRow(summaryTable, "Chit Account No:", report.getEnrolment().getEnrolmentNumber(), boldFont, regularFont);
            addSummaryRow(summaryTable, "Customer Name:", report.getEnrolment().getCustomerName(), boldFont, regularFont);
            addSummaryRow(summaryTable, "Customer Phone:", report.getEnrolment().getCustomerPhone(), boldFont, regularFont);
            addSummaryRow(summaryTable, "Scheme Plan:", report.getEnrolment().getPlanName(), boldFont, regularFont);
            addSummaryRow(summaryTable, "Monthly Instalment:", "₹" + (report.getEnrolment().getMonthlyCommitmentPaise() / 100), boldFont, regularFont);
            addSummaryRow(summaryTable, "Maturity Date:", report.getEnrolment().getMaturityDate().toString(), boldFont, regularFont);
            addSummaryRow(summaryTable, "Total Amount Paid:", "₹" + (report.getTotalPaidPaise() / 100), boldFont, boldFont);
            addSummaryRow(summaryTable, "Accumulated Gold Weight:", report.getTotalWeightGrams() + " grams", boldFont, boldFont);
            addSummaryRow(summaryTable, "Current Status:", report.getEnrolment().getStatus(), boldFont, boldFont);

            document.add(summaryTable);

            // Ledger Entries Table
            Paragraph ledgerHeading = new Paragraph("Transaction Ledger Entries", boldFont);
            ledgerHeading.setSpacingAfter(8);
            document.add(ledgerHeading);

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1.5f, 2.5f, 2.0f, 2.0f, 2.5f});

            addHeaderCell(table, "Entry #", boldFont);
            addHeaderCell(table, "Type", boldFont);
            addHeaderCell(table, "Amount (₹)", boldFont);
            addHeaderCell(table, "Gold (g)", boldFont);
            addHeaderCell(table, "Balance (₹ / g)", boldFont);

            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
            for (var entry : report.getLedgerEntries()) {
                table.addCell(new Phrase(String.valueOf(entry.getEntryNumber()), regularFont));
                table.addCell(new Phrase(entry.getEntryType(), regularFont));
                table.addCell(new Phrase("₹" + (entry.getAmountPaise() / 100), regularFont));
                table.addCell(new Phrase(entry.getMetalWeightGrams() != null ? entry.getMetalWeightGrams().toString() + " g" : "—", regularFont));
                table.addCell(new Phrase("₹" + (entry.getRunningBalancePaise() / 100) + " (" + entry.getRunningBalanceGrams() + "g)", regularFont));
            }

            document.add(table);

            // Footer disclaimer
            Paragraph footer = new Paragraph("\nPowered by AURUM White-Label Platform. Ledger entries are append-only and cryptographically verified.", regularFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate PDF statement", e);
            throw new RuntimeException("Error generating PDF statement", e);
        }
    }

    /**
     * Generate QR code image bytes for redemption voucher verification.
     */
    public byte[] generateQrCodePng(String text, int width, int height) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, width, height);
            ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);
            return pngOutputStream.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate QR code", e);
            throw new RuntimeException("Error generating QR code", e);
        }
    }

    private void addSummaryRow(PdfPTable table, String label, String val, Font labelFont, Font valFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setBorder(Rectangle.NO_BORDER);
        PdfPCell c2 = new PdfPCell(new Phrase(val != null ? val : "—", valFont));
        c2.setBorder(Rectangle.NO_BORDER);
        table.addCell(c1);
        table.addCell(c2);
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(6);
        table.addCell(cell);
    }
}

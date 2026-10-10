package com.aurum.payment.service;

import com.aurum.payment.domain.PaymentTransaction;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
public class PaymentInvoicePdfService {

    /**
     * Generates official PDF Tax Receipt using OpenPDF.
     */
    public byte[] generatePaymentReceiptPdf(
            PaymentTransaction tx,
            String storeName,
            String gstin,
            String storeAddress,
            String storePhone,
            String customerName,
            String customerPhone,
            String enrolmentNumber,
            String planName
    ) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Font.NORMAL);
            Font subHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Font.NORMAL);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Font.NORMAL);
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Font.NORMAL);

            // Store Header
            Paragraph title = new Paragraph(storeName != null ? storeName : "AURUM Jewellers", headerFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            if (storeAddress != null) {
                Paragraph addr = new Paragraph(storeAddress, regularFont);
                addr.setAlignment(Element.ALIGN_CENTER);
                document.add(addr);
            }

            if (gstin != null) {
                Paragraph gst = new Paragraph("GSTIN: " + gstin + (storePhone != null ? " • Phone: " + storePhone : ""), regularFont);
                gst.setAlignment(Element.ALIGN_CENTER);
                document.add(gst);
            }

            Paragraph receiptHeading = new Paragraph("OFFICIAL INSTALMENT PAYMENT RECEIPT", subHeaderFont);
            receiptHeading.setAlignment(Element.ALIGN_CENTER);
            receiptHeading.setSpacingBefore(12);
            receiptHeading.setSpacingAfter(15);
            document.add(receiptHeading);

            // Metadata Table
            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);
            metaTable.setSpacingAfter(15);

            addMetaRow(metaTable, "Receipt No:", tx.getReceiptNumber(), boldFont, boldFont);
            addMetaRow(metaTable, "Date & Time:", tx.getCreatedAt() != null ? tx.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss")) : "—", boldFont, regularFont);
            addMetaRow(metaTable, "Order ID:", tx.getOrderId(), boldFont, regularFont);
            addMetaRow(metaTable, "Payment Gateway:", tx.getGateway(), boldFont, regularFont);
            addMetaRow(metaTable, "Payment Method:", tx.getPaymentMethod() != null ? tx.getPaymentMethod() : "UPI", boldFont, regularFont);
            if (tx.getUpiRrn() != null) {
                addMetaRow(metaTable, "UPI RRN:", tx.getUpiRrn(), boldFont, regularFont);
            }
            addMetaRow(metaTable, "Customer Name:", customerName != null ? customerName : "—", boldFont, regularFont);
            addMetaRow(metaTable, "Customer Phone:", customerPhone != null ? customerPhone : "—", boldFont, regularFont);
            addMetaRow(metaTable, "Chit Account No:", enrolmentNumber != null ? enrolmentNumber : "—", boldFont, boldFont);
            addMetaRow(metaTable, "Scheme Plan:", planName != null ? planName : "—", boldFont, regularFont);
            if (tx.getInstalmentNumber() != null) {
                addMetaRow(metaTable, "Instalment #:", String.valueOf(tx.getInstalmentNumber()), boldFont, boldFont);
            }

            document.add(metaTable);

            // Particulars & Amount Table
            PdfPTable itemTable = new PdfPTable(4);
            itemTable.setWidthPercentage(100);
            itemTable.setWidths(new float[]{40, 20, 20, 20});
            itemTable.setSpacingAfter(15);

            addHeaderCell(itemTable, "Description", boldFont);
            addHeaderCell(itemTable, "SAC Code", boldFont);
            addHeaderCell(itemTable, "Status", boldFont);
            addHeaderCell(itemTable, "Amount (₹)", boldFont);

            double rupees = tx.getAmountPaise() / 100.0;
            String desc = "Monthly Scheme Instalment" + (tx.getInstalmentNumber() != null ? " #" + tx.getInstalmentNumber() : "");
            addContentCell(itemTable, desc, regularFont, Element.ALIGN_LEFT);
            addContentCell(itemTable, "9971", regularFont, Element.ALIGN_CENTER);
            addContentCell(itemTable, tx.getStatus(), boldFont, Element.ALIGN_CENTER);
            addContentCell(itemTable, String.format("₹%,.2f", rupees), boldFont, Element.ALIGN_RIGHT);

            document.add(itemTable);

            // Total Block
            Paragraph totalPara = new Paragraph(String.format("TOTAL AMOUNT RECEIVED: ₹%,.2f", rupees), subHeaderFont);
            totalPara.setAlignment(Element.ALIGN_RIGHT);
            totalPara.setSpacingAfter(20);
            document.add(totalPara);

            // Cryptographic disclaimer
            Paragraph footer = new Paragraph(
                    "This is a system-generated receipt. Ledger entries are append-only and cryptographically verified on the AURUM platform.",
                    regularFont
            );
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate payment receipt PDF", e);
            throw new RuntimeException("Error generating receipt PDF", e);
        }
    }

    private void addMetaRow(PdfPTable table, String label, String val, Font labelFont, Font valFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setBorder(Rectangle.NO_BORDER);
        PdfPCell c2 = new PdfPCell(new Phrase(val, valFont));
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

    private void addContentCell(PdfPTable table, String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(6);
        table.addCell(cell);
    }
}

package com.aurum.payment.service;

import com.aurum.payment.domain.PaymentTransaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

@Slf4j
@Service
public class ReceiptPrinterService {

    private static final byte ESC = 0x1B;
    private static final byte GS = 0x1D;

    /**
     * Generate ESC/POS byte sequence for 2-inch (58mm, 32-column) or 3-inch (80mm, 48-column) thermal printers.
     */
    public byte[] generateEscPosBytes(
            PaymentTransaction tx,
            String storeName,
            String gstin,
            String storeAddress,
            String storePhone,
            String customerName,
            String customerPhone,
            String enrolmentNumber,
            String planName,
            int paperWidthMm
    ) {
        int lineWidth = (paperWidthMm == 58) ? 32 : 48;
        String divider = "-".repeat(lineWidth);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // 1. Initialize Printer (ESC @)
            out.write(new byte[]{ESC, 0x40});

            // 2. Center Align (ESC a 1)
            out.write(new byte[]{ESC, 0x61, 0x01});

            // 3. Double-height & bold for Store Name (GS ! 0x11, ESC E 1)
            out.write(new byte[]{GS, 0x21, 0x11, ESC, 0x45, 0x01});
            out.write((storeName != null ? storeName : "AURUM JEWELLERS").getBytes(StandardCharsets.UTF_8));
            out.write(new byte[]{0x0A});

            // Reset size to normal, bold off
            out.write(new byte[]{GS, 0x21, 0x00, ESC, 0x45, 0x00});

            if (storeAddress != null && !storeAddress.isBlank()) {
                out.write((storeAddress + "\n").getBytes(StandardCharsets.UTF_8));
            }
            if (gstin != null && !gstin.isBlank()) {
                out.write(("GSTIN: " + gstin + "\n").getBytes(StandardCharsets.UTF_8));
            }
            if (storePhone != null && !storePhone.isBlank()) {
                out.write(("Tel: " + storePhone + "\n").getBytes(StandardCharsets.UTF_8));
            }

            out.write((divider + "\n").getBytes(StandardCharsets.UTF_8));
            out.write(new byte[]{ESC, 0x45, 0x01}); // Bold
            out.write("OFFICIAL INSTALMENT RECEIPT\n".getBytes(StandardCharsets.UTF_8));
            out.write(new byte[]{ESC, 0x45, 0x00}); // Bold off
            out.write((divider + "\n").getBytes(StandardCharsets.UTF_8));

            // 4. Left Align (ESC a 0)
            out.write(new byte[]{ESC, 0x61, 0x00});

            String dateTimeStr = tx.getCreatedAt() != null
                    ? tx.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"))
                    : "";

            writeRow(out, "Receipt No:", tx.getReceiptNumber(), lineWidth);
            writeRow(out, "Date & Time:", dateTimeStr, lineWidth);
            writeRow(out, "Order ID:", tx.getOrderId(), lineWidth);
            writeRow(out, "Payment Mode:", (tx.getPaymentMethod() != null ? tx.getPaymentMethod() : "UPI"), lineWidth);
            if (tx.getUpiRrn() != null && !tx.getUpiRrn().isBlank()) {
                writeRow(out, "UPI Ref/RRN:", tx.getUpiRrn(), lineWidth);
            }

            out.write((divider + "\n").getBytes(StandardCharsets.UTF_8));

            // Customer & Chit Details
            if (customerName != null) {
                writeRow(out, "Customer:", customerName, lineWidth);
            }
            if (customerPhone != null) {
                writeRow(out, "Phone:", customerPhone, lineWidth);
            }
            if (enrolmentNumber != null) {
                writeRow(out, "Chit Account:", enrolmentNumber, lineWidth);
            }
            if (planName != null) {
                writeRow(out, "Scheme:", planName, lineWidth);
            }
            if (tx.getInstalmentNumber() != null) {
                writeRow(out, "Instalment #:", String.valueOf(tx.getInstalmentNumber()), lineWidth);
            }

            out.write((divider + "\n").getBytes(StandardCharsets.UTF_8));

            // 5. Total Amount Row (Bold, Double height)
            out.write(new byte[]{ESC, 0x45, 0x01}); // Bold
            double rupees = tx.getAmountPaise() / 100.0;
            String amountFormatted = String.format("Rs. %,.2f", rupees);
            writeRow(out, "AMOUNT PAID:", amountFormatted, lineWidth);
            out.write(new byte[]{ESC, 0x45, 0x00}); // Bold off

            out.write((divider + "\n").getBytes(StandardCharsets.UTF_8));

            // 6. Footer (Center align)
            out.write(new byte[]{ESC, 0x61, 0x01});
            out.write("Thank you for saving with us!\n".getBytes(StandardCharsets.UTF_8));
            out.write("Ledger entries are tamper-proof.\n".getBytes(StandardCharsets.UTF_8));
            out.write("Powered by AURUM Jewellery Platform\n\n".getBytes(StandardCharsets.UTF_8));

            // 7. Feed 3 lines and cut paper (GS V 66 0)
            out.write(new byte[]{0x0A, 0x0A, 0x0A});
            out.write(new byte[]{GS, 0x56, 0x42, 0x00});

            return out.toByteArray();
        } catch (IOException e) {
            log.error("Failed to generate ESC/POS receipt bytes", e);
            return new byte[0];
        }
    }

    /**
     * Generate plain-text formatted preview for UI inspection.
     */
    public String generatePrintableText(
            PaymentTransaction tx,
            String storeName,
            String gstin,
            String customerName,
            String customerPhone,
            String enrolmentNumber,
            String planName,
            int paperWidthMm
    ) {
        int width = (paperWidthMm == 58) ? 32 : 48;
        String divider = "-".repeat(width);
        StringBuilder sb = new StringBuilder();

        sb.append(centerText(storeName != null ? storeName : "AURUM JEWELLERS", width)).append("\n");
        if (gstin != null) sb.append(centerText("GSTIN: " + gstin, width)).append("\n");
        sb.append(divider).append("\n");
        sb.append(centerText("OFFICIAL INSTALMENT RECEIPT", width)).append("\n");
        sb.append(divider).append("\n");

        sb.append(formatRow("Receipt No:", tx.getReceiptNumber(), width)).append("\n");
        sb.append(formatRow("Date:", tx.getCreatedAt() != null ? tx.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm")) : "", width)).append("\n");
        sb.append(formatRow("Payment Mode:", tx.getPaymentMethod() != null ? tx.getPaymentMethod() : "UPI", width)).append("\n");
        if (customerName != null) sb.append(formatRow("Customer:", customerName, width)).append("\n");
        if (enrolmentNumber != null) sb.append(formatRow("Account:", enrolmentNumber, width)).append("\n");
        if (tx.getInstalmentNumber() != null) sb.append(formatRow("Instalment #:", String.valueOf(tx.getInstalmentNumber()), width)).append("\n");

        sb.append(divider).append("\n");
        double rupees = tx.getAmountPaise() / 100.0;
        sb.append(formatRow("AMOUNT PAID:", String.format("Rs. %,.2f", rupees), width)).append("\n");
        sb.append(divider).append("\n");
        sb.append(centerText("Thank you for saving with us!", width)).append("\n");

        return sb.toString();
    }

    private void writeRow(ByteArrayOutputStream out, String label, String val, int width) throws IOException {
        String line = formatRow(label, val != null ? val : "—", width) + "\n";
        out.write(line.getBytes(StandardCharsets.UTF_8));
    }

    private String formatRow(String label, String value, int width) {
        int spaceNeeded = width - label.length() - value.length();
        if (spaceNeeded < 1) {
            return label + " " + value;
        }
        return label + " ".repeat(spaceNeeded) + value;
    }

    private String centerText(String text, int width) {
        if (text.length() >= width) return text;
        int pad = (width - text.length()) / 2;
        return " ".repeat(pad) + text;
    }
}

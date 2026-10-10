package com.aurum.payment.service;

import com.aurum.payment.domain.PaymentTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReceiptPrinterServiceTest {

    private ReceiptPrinterService printerService;

    @BeforeEach
    void setUp() {
        printerService = new ReceiptPrinterService();
    }

    @Test
    void shouldGenerateValidEscPosByteSequenceFor2InchThermalPrinter() {
        PaymentTransaction tx = PaymentTransaction.builder()
                .id(UUID.randomUUID())
                .orderId("ORD-20261011-0001")
                .receiptNumber("RCP-20261011-0001")
                .amountPaise(500000L) // ₹5,000.00
                .paymentMethod("UPI")
                .upiRrn("123456789012")
                .instalmentNumber(3)
                .createdAt(OffsetDateTime.now())
                .build();

        byte[] bytes58mm = printerService.generateEscPosBytes(
                tx,
                "Demo Jewellers",
                "33AAAAA0000A1Z5",
                "Cross Cut Road, Coimbatore",
                "+91 98400 12345",
                "Sundaram Pillai",
                "9840123456",
                "SN-2026-00001",
                "Swarna Nidhi 11M",
                58
        );

        assertThat(bytes58mm).isNotEmpty();
        // Check ESC @ initialize sequence (0x1B, 0x40)
        assertThat(bytes58mm[0]).isEqualTo((byte) 0x1B);
        assertThat(bytes58mm[1]).isEqualTo((byte) 0x40);

        // Check Paper Cut sequence at end (GS V 66 0 -> 0x1D, 0x56, 0x42, 0x00)
        int len = bytes58mm.length;
        assertThat(bytes58mm[len - 4]).isEqualTo((byte) 0x1D);
        assertThat(bytes58mm[len - 3]).isEqualTo((byte) 0x56);
        assertThat(bytes58mm[len - 2]).isEqualTo((byte) 0x42);
        assertThat(bytes58mm[len - 1]).isEqualTo((byte) 0x00);
    }

    @Test
    void shouldGeneratePrintableTextPreviewWithCleanAlignment() {
        PaymentTransaction tx = PaymentTransaction.builder()
                .orderId("ORD-20261011-0002")
                .receiptNumber("RCP-20261011-0002")
                .amountPaise(250000L)
                .paymentMethod("CASH")
                .instalmentNumber(1)
                .createdAt(OffsetDateTime.now())
                .build();

        String preview = printerService.generatePrintableText(
                tx,
                "Demo Jewellers",
                "33AAAAA0000A1Z5",
                "Lakshmi Amma",
                "9840999888",
                "SN-2026-00002",
                "Swarna Nidhi 11M",
                58
        );

        assertThat(preview).contains("Demo Jewellers");
        assertThat(preview).contains("RCP-20261011-0002");
        assertThat(preview).contains("Rs. 2,500.00");
        assertThat(preview).contains("AMOUNT PAID:");
    }
}

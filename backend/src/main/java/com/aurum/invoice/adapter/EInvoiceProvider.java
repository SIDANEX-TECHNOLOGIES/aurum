package com.aurum.invoice.adapter;

import java.util.UUID;

public interface EInvoiceProvider {

    /**
     * Generates an e-Invoice IRN (Invoice Reference Number) and QR payload for B2B GST compliance.
     */
    EInvoiceResult generateEInvoice(UUID tenantId, String invoiceNumber, Long taxableAmountPaise, Long gstPaise, String buyerGstin);

    record EInvoiceResult(
            boolean success,
            String irn,
            String ackNo,
            String ackDate,
            String signedQrCode,
            String status
    ) {}
}

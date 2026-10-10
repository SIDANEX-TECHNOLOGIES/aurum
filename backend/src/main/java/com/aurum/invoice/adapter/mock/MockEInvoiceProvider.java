package com.aurum.invoice.adapter.mock;

import com.aurum.invoice.adapter.EInvoiceProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "aurum.einvoice.provider", havingValue = "mock", matchIfMissing = true)
public class MockEInvoiceProvider implements EInvoiceProvider {

    private static final Logger log = LoggerFactory.getLogger(MockEInvoiceProvider.class);

    @Override
    public EInvoiceResult generateEInvoice(UUID tenantId, String invoiceNumber, Long taxableAmountPaise, Long gstPaise, String buyerGstin) {
        String mockIrn = "IRN" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        String ackNo = "12" + System.currentTimeMillis() / 1000;
        String ackDate = OffsetDateTime.now().toString();
        String signedQr = "MOCK_EINV_QR_" + invoiceNumber + "_" + mockIrn;

        log.info("[MOCK-EINVOICE] Generated mock e-invoice for tenant: {}, invoice: {}, IRN: {}", tenantId, invoiceNumber, mockIrn);

        return new EInvoiceResult(
                true,
                mockIrn,
                ackNo,
                ackDate,
                signedQr,
                "ACT"
        );
    }
}

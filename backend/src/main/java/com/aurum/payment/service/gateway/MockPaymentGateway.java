package com.aurum.payment.service.gateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Component("mockPaymentGateway")
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public String getGatewayName() {
        return "MOCK";
    }

    @Override
    public CreateGatewayOrderResult createOrder(
            String orderId,
            long amountPaise,
            String currency,
            String receipt,
            String customerNote,
            Map<String, String> tenantKeys
    ) {
        String mockGatewayOrderId = "mock_order_" + orderId.replace("-", "").toLowerCase();
        log.info("[MOCK GATEWAY] Order created: {} for amount ₹{}", mockGatewayOrderId, amountPaise / 100.0);
        return CreateGatewayOrderResult.builder()
                .gatewayOrderId(mockGatewayOrderId)
                .status("CREATED")
                .rawResponse("{\"mock\":true,\"order_id\":\"" + mockGatewayOrderId + "\"}")
                .build();
    }

    @Override
    public VerifyGatewayResult verifyPayment(
            String orderId,
            String paymentId,
            String signature,
            Map<String, String> tenantKeys
    ) {
        // In mock mode, if signature is "mock_fail" it fails; otherwise succeeds
        if ("mock_fail".equalsIgnoreCase(signature)) {
            return VerifyGatewayResult.builder()
                    .verified(false)
                    .failureMessage("Simulated mock payment failure")
                    .status("FAILED")
                    .build();
        }

        String effectivePaymentId = (paymentId != null && !paymentId.isBlank())
                ? paymentId
                : "mock_pay_" + UUID.randomUUID().toString().substring(0, 8);

        log.info("[MOCK GATEWAY] Verified payment: {} for order: {}", effectivePaymentId, orderId);

        return VerifyGatewayResult.builder()
                .verified(true)
                .gatewayPaymentId(effectivePaymentId)
                .paymentMethod("UPI")
                .status("CAPTURED")
                .build();
    }
}

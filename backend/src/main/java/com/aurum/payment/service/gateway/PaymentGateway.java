package com.aurum.payment.service.gateway;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

public interface PaymentGateway {

    String getGatewayName();

    CreateGatewayOrderResult createOrder(
            String orderId,
            long amountPaise,
            String currency,
            String receipt,
            String customerNote,
            Map<String, String> tenantKeys
    );

    VerifyGatewayResult verifyPayment(
            String orderId,
            String paymentId,
            String signature,
            Map<String, String> tenantKeys
    );

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class CreateGatewayOrderResult {
        private String gatewayOrderId;
        private String status;
        private String rawResponse;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class VerifyGatewayResult {
        private boolean verified;
        private String gatewayPaymentId;
        private String paymentMethod;
        private String status;
        private String failureMessage;
    }
}

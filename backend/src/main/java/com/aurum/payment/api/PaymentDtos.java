package com.aurum.payment.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public class PaymentDtos {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreatePaymentOrderRequest {
        private UUID customerId;
        private UUID enrolmentId;
        private Integer instalmentNumber;

        @NotNull(message = "Amount in paise is required")
        @Min(value = 100, message = "Amount must be at least ₹1 (100 paise)")
        private Long amountPaise;

        @Builder.Default
        private String gateway = "MOCK"; // MOCK, RAZORPAY, CASH, UPI_MANUAL

        @Builder.Default
        private String paymentMethod = "UPI"; // UPI, CARD, CASH, NETBANKING

        private String idempotencyKey;
        private String customerNote;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentOrderResponse {
        private UUID transactionId;
        private String orderId;
        private String receiptNumber;
        private Long amountPaise;
        private String currency;
        private String gateway;
        private String gatewayOrderId;
        private String status;
        private String upiIntentUri;
        private String upiQrBase64;
        private Map<String, String> upiDeepLinks;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VerifyPaymentRequest {
        @NotNull(message = "Order ID is required")
        private String orderId;

        private String gatewayPaymentId;
        private String gatewaySignature;
        private String upiVpa;
        private String upiRrn;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentTransactionResponse {
        private UUID id;
        private UUID tenantId;
        private String orderId;
        private UUID customerId;
        private String customerName;
        private String customerPhone;
        private UUID enrolmentId;
        private String enrolmentNumber;
        private Integer instalmentNumber;
        private String gateway;
        private String gatewayOrderId;
        private String gatewayPaymentId;
        private Long amountPaise;
        private String currency;
        private String status;
        private String paymentMethod;
        private String upiVpa;
        private String upiRrn;
        private String receiptNumber;
        private String failureReason;
        private OffsetDateTime reconciledAt;
        private String reconciledBy;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ManualReconcileRequest {
        @NotNull(message = "Action is required (RECONCILE or FLAG_MISMATCH)")
        private String action; // RECONCILE, FLAG_MISMATCH, FORCE_SUCCESS

        private String notes;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ThermalReceiptResponse {
        private String receiptNumber;
        private int paperWidthMm; // 58 or 80
        private String escposBase64;
        private String printableText;
    }
}

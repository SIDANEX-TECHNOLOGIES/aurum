package com.aurum.agent.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class AgentDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DueCustomerItem {
        private UUID customerId;
        private String customerName;
        private String customerPhone;
        private String address;
        private String area;
        private Integer routeOrder;
        private UUID enrolmentId;
        private String planName;
        private Integer instalmentNumber;
        private Long dueAmountPaise;
        private Integer overdueDays;
        private BigDecimal metalGramsExpected;
        private String preferredTimeSlot;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecordCollectionRequest {
        @NotBlank
        private String idempotencyKey;

        @NotBlank
        private String collectionType; // SCHEME_INSTALMENT, DIGI_GOLD_TOPUP

        @NotNull
        private UUID customerId;

        private UUID enrolmentId;
        private Integer instalmentNumber;

        @NotBlank
        private String paymentMode; // CASH, UPI_QR, CHEQUE

        @NotNull
        private Long amountPaise;

        private BigDecimal metalGrams;
        private Long ratePaisePerGram;
        private BigDecimal latitude;
        private BigDecimal longitude;
        private String chequeNumber;
        private String chequeBank;
        private OffsetDateTime collectedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BatchCollectionSyncRequest {
        @NotNull
        private List<RecordCollectionRequest> collections;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CollectionReceiptResponse {
        private String idempotencyKey;
        private String receiptNumber;
        private String status; // SYNCED, ALREADY_SYNCED
        private Long amountPaise;
        private String paymentMode;
        private OffsetDateTime collectedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BatchCollectionSyncResponse {
        private Integer processedCount;
        private List<CollectionReceiptResponse> receipts;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecordVisitRequest {
        @NotNull
        private UUID customerId;

        @NotBlank
        private String visitStatus; // VISITED_COLLECTED, NOT_AVAILABLE, PROMISE_TO_PAY, REFUSED

        private LocalDate promiseDate;
        private String remarks;
        private BigDecimal latitude;
        private BigDecimal longitude;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AgentDailySummaryResponse {
        private UUID agentId;
        private String agentName;
        private String assignedArea;
        private Long totalCashPaise;
        private Long totalUpiPaise;
        private Long totalChequePaise;
        private Long totalCollectedPaise;
        private Integer collectionsCount;
        private Long cashInHandPaise;
        private Long dailyTargetPaise;
        private String handoverStatus;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SubmitHandoverRequest {
        @NotNull
        private Long cashHandedOverPaise;

        private String remarks;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HandoverDetailsResponse {
        private UUID id;
        private UUID agentId;
        private String agentName;
        private LocalDate handoverDate;
        private Long totalCollectedCashPaise;
        private Long totalCollectedUpiPaise;
        private Long totalCollectedChequePaise;
        private Long cashHandedOverPaise;
        private Long variancePaise;
        private String status;
        private UUID cashierId;
        private OffsetDateTime approvedAt;
        private String remarks;
        private OffsetDateTime createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReviewHandoverRequest {
        @NotBlank
        private String action; // APPROVE, DISPUTE

        private String remarks;
    }
}

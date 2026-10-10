package com.aurum.digigold.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public class DigiGoldDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DigiQuoteRequest {
        @NotBlank
        private String metal; // GOLD, SILVER

        private Long amountPaise;
        private BigDecimal grams;

        @NotBlank
        private String quoteType; // BUY, SELL
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DigiQuoteResponse {
        private String quoteId;
        private String metal;
        private BigDecimal grams;
        private Long ratePaisePerGram;
        private Long totalPaise;
        private String quoteType;
        private OffsetDateTime expiresAt;
        private Long secondsRemaining;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BuyDigiMetalRequest {
        @NotBlank
        private String quoteId;

        private UUID paymentTransactionId;
        private Boolean autoConfirmMockPayment; // For testing and instant checkout
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SellDigiMetalRequest {
        @NotBlank
        private String quoteId;

        @NotNull
        @DecimalMin("0.001")
        private BigDecimal grams;

        @NotBlank
        private String payoutChannel; // UPI, BANK_TRANSFER

        @NotBlank
        private String payoutDetails; // UPI ID or Bank account
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WalletHoldingsResponse {
        private UUID walletId;
        private UUID customerId;
        private BigDecimal goldGrams;
        private BigDecimal silverGrams;
        private Long currentGoldRatePaise;
        private Long currentSilverRatePaise;
        private Long goldValuationPaise;
        private Long silverValuationPaise;
        private Long totalPortfolioValuationPaise;
        private Long averageGoldBuyRatePaise;
        private Long goldProfitLossPaise;
        private Boolean disclaimerAccepted;
        private OffsetDateTime disclaimerAcceptedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AcceptDisclaimerRequest {
        @NotNull
        private Boolean accepted;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateSipRequest {
        @NotBlank
        private String metal;

        @NotNull
        @Min(10000) // Minimum ₹100
        private Long amountPaise;

        @NotBlank
        private String frequency; // DAILY, WEEKLY, MONTHLY
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SipResponse {
        private UUID id;
        private UUID customerId;
        private String metal;
        private Long amountPaise;
        private String frequency;
        private String status;
        private LocalDate nextRunDate;
        private Long totalInvestedPaise;
        private BigDecimal totalGramsAccumulated;
        private Integer executionsCount;
        private OffsetDateTime createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SellPayoutResponse {
        private UUID id;
        private UUID customerId;
        private String customerName;
        private String customerPhone;
        private String metal;
        private BigDecimal grams;
        private Long ratePaisePerGram;
        private Long amountPaise;
        private String payoutChannel;
        private String payoutDetails;
        private String status;
        private String referenceId;
        private OffsetDateTime reviewedAt;
        private String rejectionReason;
        private OffsetDateTime createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReviewPayoutRequest {
        @NotBlank
        private String action; // APPROVE, REJECT, PROCESS

        private String referenceId;
        private String rejectionReason;
    }
}

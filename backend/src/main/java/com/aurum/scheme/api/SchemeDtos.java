package com.aurum.scheme.api;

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
import java.util.List;
import java.util.UUID;

public class SchemeDtos {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateSchemePlanRequest {
        @NotBlank(message = "Plan name is required")
        private String name;

        @NotBlank(message = "Plan code is required")
        private String code;

        private String description;

        @NotBlank(message = "Plan type is required (AMOUNT_FIXED, AMOUNT_FLEXIBLE, WEIGHT_ACCUMULATION)")
        private String planType;

        @NotBlank(message = "Metal is required (GOLD, SILVER)")
        private String metal;

        @NotNull(message = "Duration in months is required")
        @Min(value = 1, message = "Duration must be at least 1 month")
        private Integer durationMonths;

        private Long instalmentAmountPaise;
        private Long minAmountPaise;
        private Long maxAmountPaise;
        private String dueDayRule;
        private Integer fixedDueDay;
        private Integer graceDays;
        private String lateFeeRule;
        private Long lateFeeValue;
        private String bonusRule;
        private Long bonusValue;
        private String maturityBenefitType;
        private String termsAndConditions;
        private String branchApplicability;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SchemePlanResponse {
        private UUID id;
        private UUID tenantId;
        private String name;
        private String code;
        private String description;
        private String planType;
        private String metal;
        private Integer durationMonths;
        private Long instalmentAmountPaise;
        private Long minAmountPaise;
        private Long maxAmountPaise;
        private String dueDayRule;
        private Integer fixedDueDay;
        private Integer graceDays;
        private String lateFeeRule;
        private Long lateFeeValue;
        private String bonusRule;
        private Long bonusValue;
        private String maturityBenefitType;
        private String termsAndConditions;
        private Boolean active;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PreviewScheduleItem {
        private int instalmentNumber;
        private LocalDate dueDate;
        private LocalDate gracePeriodEndDate;
        private Long expectedAmountPaise;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PreviewScheduleResponse {
        private String planName;
        private String planType;
        private int totalInstalments;
        private Long totalCommitmentPaise;
        private Long estimatedBonusPaise;
        private LocalDate estimatedMaturityDate;
        private List<PreviewScheduleItem> schedules;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EnrolSchemeRequest {
        @NotNull(message = "Scheme plan ID is required")
        private UUID schemePlanId;

        @NotNull(message = "Customer ID is required")
        private UUID customerId;

        private UUID branchId;
        private Long monthlyCommitmentPaise;
        private LocalDate startDate;
        private String nomineeName;
        private String nomineeRelationship;
        private String nomineePhone;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SchemeEnrolmentResponse {
        private UUID id;
        private UUID tenantId;
        private String enrolmentNumber;
        private UUID schemePlanId;
        private String planName;
        private String planType;
        private String metal;
        private UUID customerId;
        private String customerName;
        private String customerPhone;
        private UUID branchId;
        private LocalDate startDate;
        private LocalDate maturityDate;
        private String status;
        private Long monthlyCommitmentPaise;
        private Long totalPaidPaise;
        private BigDecimal totalWeightGrams;
        private Long bonusEarnedPaise;
        private String nomineeName;
        private String nomineeRelationship;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InstalmentScheduleResponse {
        private UUID id;
        private int instalmentNumber;
        private LocalDate dueDate;
        private LocalDate gracePeriodEndDate;
        private Long expectedAmountPaise;
        private Long paidAmountPaise;
        private BigDecimal paidWeightGrams;
        private Long metalRatePaisePerGram;
        private String status;
        private OffsetDateTime paidAt;
        private Long lateFeeAssessedPaise;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecordPaymentRequest {
        @NotNull(message = "Instalment number is required")
        private Integer instalmentNumber;

        @NotNull(message = "Payment amount in paise is required")
        @Min(value = 100, message = "Amount must be at least ₹1 (100 paise)")
        private Long amountPaise;

        private Long metalRatePaisePerGram;
        private String paymentMode;
        private String referenceId;
        private String narration;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SchemeLedgerEntryResponse {
        private UUID id;
        private Long entryNumber;
        private String entryType;
        private Long amountPaise;
        private BigDecimal metalWeightGrams;
        private Long metalRatePaisePerGram;
        private Long runningBalancePaise;
        private BigDecimal runningBalanceGrams;
        private String referenceId;
        private String narration;
        private String actorType;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChitLedgerReportResponse {
        private SchemeEnrolmentResponse enrolment;
        private List<InstalmentScheduleResponse> schedules;
        private List<SchemeLedgerEntryResponse> ledgerEntries;
        private Long totalExpectedPaise;
        private Long totalPaidPaise;
        private Long balancePendingPaise;
        private BigDecimal totalWeightGrams;
        private Long bonusPaise;
        private int completedInstalments;
        private int totalInstalments;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RequestRedemptionRequest {
        private String requestedFulfillment; // STORE_PICKUP, HOME_DELIVERY, DIGITAL_VOUCHER
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewRedemptionRequest {
        @NotBlank(message = "Status is required (ACTIVE or REJECTED)")
        private String status;
        private String rejectionReason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConsumeVoucherRequest {
        @NotBlank(message = "QR verification token or voucher code is required")
        private String tokenOrCode;
        private UUID branchId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RedemptionVoucherResponse {
        private UUID id;
        private String voucherCode;
        private UUID enrolmentId;
        private String enrolmentNumber;
        private UUID customerId;
        private String customerName;
        private String benefitType;
        private Long voucherAmountPaise;
        private BigDecimal goldWeightGrams;
        private String status;
        private String qrVerificationToken;
        private String requestedFulfillment;
        private LocalDate expiryDate;
        private OffsetDateTime approvedAt;
        private OffsetDateTime consumedAt;
        private OffsetDateTime createdAt;
    }
}

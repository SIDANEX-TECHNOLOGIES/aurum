package com.aurum.loyalty.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class LoyaltyDtos {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LoyaltyTierDto {
        private UUID id;
        private String tierCode;
        private String tierName;
        private Long minPointsRequired;
        private BigDecimal pointsMultiplier;
        private String perksDescription;
        private String badgeColor;
        private Integer displayOrder;
        private Boolean isActive;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateTierRequest {
        @NotBlank(message = "tierCode is required")
        private String tierCode;
        @NotBlank(message = "tierName is required")
        private String tierName;
        @NotNull(message = "minPointsRequired is required")
        private Long minPointsRequired;
        @NotNull(message = "pointsMultiplier is required")
        private BigDecimal pointsMultiplier;
        private String perksDescription;
        private String badgeColor;
        private Integer displayOrder;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomerLoyaltyAccountDto {
        private UUID customerId;
        private String customerName;
        private String customerCode;
        private LoyaltyTierDto currentTier;
        private Long totalPointsBalance;
        private Long lifetimePointsEarned;
        private Long lifetimePointsRedeemed;
        private String nextTierName;
        private Long pointsToNextTier;
        private long unscratchedCardsCount;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PointsLedgerEntryDto {
        private UUID id;
        private UUID customerId;
        private String entryType;
        private Long points;
        private Long balanceAfter;
        private String sourceReferenceType;
        private String sourceReferenceId;
        private String description;
        private OffsetDateTime expiresAt;
        private OffsetDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AdjustPointsRequest {
        @NotNull(message = "customerId is required")
        private UUID customerId;
        @NotNull(message = "points is required")
        private Long points;
        @NotBlank(message = "description is required")
        private String description;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RewardCatalogItemDto {
        private UUID id;
        private String rewardCode;
        private String title;
        private String description;
        private String category;
        private Long pointsCost;
        private Long rewardValuePaise;
        private Long minBillAmountPaise;
        private Integer validityDays;
        private Integer stockQuantity;
        private Boolean isActive;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateRewardItemRequest {
        @NotBlank(message = "rewardCode is required")
        private String rewardCode;
        @NotBlank(message = "title is required")
        private String title;
        private String description;
        private String category;
        @NotNull(message = "pointsCost is required")
        private Long pointsCost;
        private Long rewardValuePaise;
        private Long minBillAmountPaise;
        private Integer validityDays;
        private Integer stockQuantity;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RedeemRewardRequest {
        @NotNull(message = "rewardCatalogId is required")
        private UUID rewardCatalogId;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomerRewardVoucherDto {
        private UUID id;
        private String voucherCode;
        private String rewardTitle;
        private String category;
        private Long pointsSpent;
        private Long discountAmountPaise;
        private String status;
        private OffsetDateTime validUntil;
        private OffsetDateTime redeemedAt;
        private String redeemedBillRef;
        private OffsetDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConsumeVoucherRequest {
        @NotBlank(message = "voucherCode is required")
        private String voucherCode;
        private String billReference;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReferralTreeDto {
        private UUID id;
        private UUID referrerCustomerId;
        private UUID refereeCustomerId;
        private String refereeName;
        private String refereePhone;
        private String referralCodeUsed;
        private Integer level;
        private String status;
        private Long referrerRewardPoints;
        private Long refereeRewardPoints;
        private OffsetDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomerReferralSummaryDto {
        private String referralCode;
        private long totalReferredCount;
        private long qualifiedReferredCount;
        private Long totalPointsEarnedFromReferrals;
        private List<ReferralTreeDto> referrals;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ScratchCardDto {
        private UUID id;
        private String cardTitle;
        private String triggerEvent;
        private Long pointsReward;
        private Boolean isScratched;
        private OffsetDateTime scratchedAt;
        private OffsetDateTime expiresAt;
        private OffsetDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ScratchCardResultDto {
        private UUID cardId;
        private Long pointsReward;
        private Long updatedTotalBalance;
        private String message;
    }
}

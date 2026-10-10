package com.aurum.insights.api;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AnalyticsDtos {

    @Builder
    public record ExecutiveDashboardKpis(
            long todayCollectionsPaise,
            long mtdCollectionsPaise,
            long ytdCollectionsPaise,
            long activeEnrolmentsCount,
            long newEnrolmentsThisMonth,
            long retailSalesMtdPaise,
            long onlineOrdersMtdPaise,
            BigDecimal digiGoldVolumeMtdGrams,
            BigDecimal digiSilverVolumeMtdGrams,
            long overdueAmountPaise,
            long totalSchemeLiabilityPaise,
            BigDecimal schemeGoldLiabilityGrams,
            long cashPositionPaise
    ) {}

    @Builder
    public record TrendDataPoint(
            String date,
            long amountPaise,
            long transactionCount
    ) {}

    @Builder
    public record ExecutiveDashboardTrends(
            List<TrendDataPoint> dailyCollections30Days,
            Map<String, Long> metalSalesDistribution,
            Map<String, Long> paymentModeDistribution
    ) {}

    @Builder
    public record ForecastDto(
            long next30DaysExpectedCollectionsPaise,
            long next30DaysExpectedMaturitiesCount,
            BigDecimal next30DaysMaturityGoldDemandGrams,
            long next30DaysMaturityCashDemandPaise,
            double collectionConfidenceScore,
            String seasonalInsight
    ) {}

    @Builder
    public record CustomerUpcomingDueDto(
            UUID enrolmentId,
            String schemeName,
            int instalmentNo,
            LocalDate dueDate,
            long dueAmountPaise,
            boolean isOverdue
    ) {}

    @Builder
    public record CustomerDashboardDto(
            BigDecimal totalGoldAccumulatedGrams,
            long totalSavingsValuePaise,
            BigDecimal digiGoldVaultGrams,
            long digiGoldVaultValuationPaise,
            BigDecimal digiSilverVaultGrams,
            long loyaltyPointsBalance,
            long activeOrdersCount,
            List<CustomerUpcomingDueDto> upcomingDues
    ) {}
}

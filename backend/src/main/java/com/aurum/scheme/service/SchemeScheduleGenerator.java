package com.aurum.scheme.service;

import com.aurum.scheme.api.SchemeDtos.*;
import com.aurum.scheme.domain.SchemeInstalmentSchedule;
import com.aurum.scheme.domain.SchemePlan;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class SchemeScheduleGenerator {

    /**
     * Generate preview schedule without persisting to database.
     */
    public PreviewScheduleResponse generatePreview(SchemePlan plan, LocalDate startDate, Long commitmentPaise) {
        Long amountPerInstalment = commitmentPaise != null ? commitmentPaise
                : (plan.getInstalmentAmountPaise() != null ? plan.getInstalmentAmountPaise() : 500000L);

        List<PreviewScheduleItem> items = new ArrayList<>();
        for (int i = 1; i <= plan.getDurationMonths(); i++) {
            LocalDate dueDate = calculateDueDate(plan, startDate, i);
            LocalDate graceEnd = dueDate.plusDays(plan.getGraceDays() != null ? plan.getGraceDays() : 7);
            items.add(PreviewScheduleItem.builder()
                    .instalmentNumber(i)
                    .dueDate(dueDate)
                    .gracePeriodEndDate(graceEnd)
                    .expectedAmountPaise(amountPerInstalment)
                    .build());
        }

        Long totalCommitment = amountPerInstalment * plan.getDurationMonths();
        Long estimatedBonus = calculateEstimatedBonus(plan, totalCommitment, amountPerInstalment);
        LocalDate maturityDate = startDate.plusMonths(plan.getDurationMonths());

        return PreviewScheduleResponse.builder()
                .planName(plan.getName())
                .planType(plan.getPlanType())
                .totalInstalments(plan.getDurationMonths())
                .totalCommitmentPaise(totalCommitment)
                .estimatedBonusPaise(estimatedBonus)
                .estimatedMaturityDate(maturityDate)
                .schedules(items)
                .build();
    }

    /**
     * Generate persistent schedule entities for a new enrolment.
     */
    public List<SchemeInstalmentSchedule> generateEnrolmentSchedules(
            UUID tenantId, UUID enrolmentId, SchemePlan plan, LocalDate startDate, Long commitmentPaise) {
        Long amountPerInstalment = commitmentPaise != null ? commitmentPaise
                : (plan.getInstalmentAmountPaise() != null ? plan.getInstalmentAmountPaise() : 0L);

        List<SchemeInstalmentSchedule> schedules = new ArrayList<>();
        for (int i = 1; i <= plan.getDurationMonths(); i++) {
            LocalDate dueDate = calculateDueDate(plan, startDate, i);
            LocalDate graceEnd = dueDate.plusDays(plan.getGraceDays() != null ? plan.getGraceDays() : 7);

            schedules.add(SchemeInstalmentSchedule.builder()
                    .tenantId(tenantId)
                    .enrolmentId(enrolmentId)
                    .instalmentNumber(i)
                    .dueDate(dueDate)
                    .gracePeriodEndDate(graceEnd)
                    .expectedAmountPaise(amountPerInstalment)
                    .paidAmountPaise(0L)
                    .status("PENDING")
                    .lateFeeAssessedPaise(0L)
                    .build());
        }
        return schedules;
    }

    /**
     * Calculate due date based on dueDayRule.
     */
    public LocalDate calculateDueDate(SchemePlan plan, LocalDate startDate, int instalmentNumber) {
        if (plan.getDueDayRule() != null && plan.getDueDayRule().toUpperCase().startsWith("FIXED_DAY")) {
            int targetDay = plan.getFixedDueDay() != null ? plan.getFixedDueDay() : 10;
            // For instalment 1: if startDate is after targetDay in that month, first due date is in next month
            int monthOffset = (startDate.getDayOfMonth() > targetDay) ? instalmentNumber : (instalmentNumber - 1);
            LocalDate monthBase = startDate.plusMonths(monthOffset);
            int maxDayInMonth = monthBase.lengthOfMonth();
            return monthBase.withDayOfMonth(Math.min(targetDay, maxDayInMonth));
        }
        // Default to JOIN_DATE_ANNIVERSARY
        return startDate.plusMonths(instalmentNumber - 1);
    }

    /**
     * Compute late fee for an overdue schedule based on plan rule.
     */
    public long calculateLateFee(SchemePlan plan, long expectedAmountPaise) {
        String rule = plan.getLateFeeRule() != null ? plan.getLateFeeRule() : "NONE";
        long val = plan.getLateFeeValue() != null ? plan.getLateFeeValue() : 0L;

        if ("FLAT_AMOUNT".equalsIgnoreCase(rule)) {
            return val;
        } else if ("PERCENTAGE_PER_MONTH".equalsIgnoreCase(rule)) {
            // basis points: 100 bps = 1.00%
            return (expectedAmountPaise * val) / 10000L;
        }
        return 0L;
    }

    /**
     * Compute estimated bonus on maturity.
     */
    public long calculateEstimatedBonus(SchemePlan plan, long totalPaidPaise, long monthlyInstalmentPaise) {
        String rule = plan.getBonusRule() != null ? plan.getBonusRule() : "NONE";
        if ("JEWELLER_PAYS_LAST_INSTALMENT".equalsIgnoreCase(rule)) {
            return monthlyInstalmentPaise;
        } else if ("PERCENTAGE".equalsIgnoreCase(rule) || "PERCENTAGE_OF_TOTAL".equalsIgnoreCase(rule)) {
            long bps = plan.getBonusValue() != null ? plan.getBonusValue() : 0L;
            return (totalPaidPaise * bps) / 10000L;
        }
        return 0L;
    }
}

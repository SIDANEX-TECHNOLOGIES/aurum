package com.aurum.scheme.service;

import com.aurum.scheme.api.SchemeDtos.PreviewScheduleResponse;
import com.aurum.scheme.domain.SchemeInstalmentSchedule;
import com.aurum.scheme.domain.SchemePlan;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SchemeScheduleGeneratorTest {

    private SchemeScheduleGenerator generator;
    private final UUID tenantId = UUID.randomUUID();
    private final UUID enrolmentId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        generator = new SchemeScheduleGenerator();
    }

    @Test
    void shouldGeneratePreviewScheduleFor11MonthFixedPlanWithAnniversaryDueDay() {
        SchemePlan plan = SchemePlan.builder()
                .name("Swarna Nidhi 11 Months")
                .code("SWARNA-11M")
                .planType("AMOUNT_FIXED")
                .metal("GOLD")
                .durationMonths(11)
                .instalmentAmountPaise(500000L) // ₹5,000
                .dueDayRule("JOIN_DATE_ANNIVERSARY")
                .graceDays(7)
                .bonusRule("JEWELLER_PAYS_LAST_INSTALMENT")
                .build();

        LocalDate startDate = LocalDate.of(2026, 1, 15);
        PreviewScheduleResponse preview = generator.generatePreview(plan, startDate, 500000L);

        assertThat(preview.getTotalInstalments()).isEqualTo(11);
        assertThat(preview.getTotalCommitmentPaise()).isEqualTo(5500000L); // 11 * ₹5,000 = ₹55,000
        assertThat(preview.getEstimatedBonusPaise()).isEqualTo(500000L); // 1 instalment bonus = ₹5,000
        assertThat(preview.getEstimatedMaturityDate()).isEqualTo(LocalDate.of(2026, 12, 15));
        assertThat(preview.getSchedules()).hasSize(11);

        // First instalment due on start date
        assertThat(preview.getSchedules().get(0).getDueDate()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(preview.getSchedules().get(0).getGracePeriodEndDate()).isEqualTo(LocalDate.of(2026, 1, 22));

        // Second instalment due exactly 1 month later
        assertThat(preview.getSchedules().get(1).getDueDate()).isEqualTo(LocalDate.of(2026, 2, 15));
        assertThat(preview.getSchedules().get(1).getGracePeriodEndDate()).isEqualTo(LocalDate.of(2026, 2, 22));
    }

    @Test
    void shouldGeneratePreviewScheduleWithFixedDueDayOfMonth() {
        SchemePlan plan = SchemePlan.builder()
                .name("Fixed Due Day Plan")
                .code("FIXED-10")
                .planType("AMOUNT_FIXED")
                .metal("GOLD")
                .durationMonths(6)
                .instalmentAmountPaise(200000L) // ₹2,000
                .dueDayRule("FIXED_DAY_OF_MONTH")
                .fixedDueDay(10)
                .graceDays(5)
                .bonusRule("PERCENTAGE")
                .bonusValue(500L) // 5.00% = 500 bps
                .build();

        LocalDate startDate = LocalDate.of(2026, 3, 20);
        PreviewScheduleResponse preview = generator.generatePreview(plan, startDate, 200000L);

        assertThat(preview.getTotalInstalments()).isEqualTo(6);
        // First instalment due on next 10th (April 10)
        assertThat(preview.getSchedules().get(0).getDueDate()).isEqualTo(LocalDate.of(2026, 4, 10));
        assertThat(preview.getSchedules().get(0).getGracePeriodEndDate()).isEqualTo(LocalDate.of(2026, 4, 15));

        // Bonus: 5% of ₹12,000 (1,200,000 paise) = 60,000 paise (₹600)
        long totalPaid = 1200000L;
        long bonus = generator.calculateEstimatedBonus(plan, totalPaid, 200000L);
        assertThat(bonus).isEqualTo(60000L);
    }

    @Test
    void shouldGenerateEnrolmentSchedulesForWeightPlan() {
        SchemePlan plan = SchemePlan.builder()
                .name("Dhanavriddhi Weight Plan")
                .code("DHANA-WT")
                .planType("WEIGHT_ACCUMULATION")
                .metal("GOLD")
                .durationMonths(12)
                .dueDayRule("JOIN_DATE_ANNIVERSARY")
                .graceDays(7)
                .bonusRule("PERCENTAGE")
                .bonusValue(1000L) // 10%
                .build();

        LocalDate startDate = LocalDate.of(2026, 5, 1);
        List<SchemeInstalmentSchedule> schedules = generator.generateEnrolmentSchedules(
                tenantId, enrolmentId, plan, startDate, 1000000L);

        assertThat(schedules).hasSize(12);
        for (int i = 0; i < 12; i++) {
            SchemeInstalmentSchedule s = schedules.get(i);
            assertThat(s.getInstalmentNumber()).isEqualTo(i + 1);
            assertThat(s.getStatus()).isEqualTo("PENDING");
            assertThat(s.getExpectedAmountPaise()).isEqualTo(1000000L);
            assertThat(s.getTenantId()).isEqualTo(tenantId);
            assertThat(s.getEnrolmentId()).isEqualTo(enrolmentId);
        }
    }
}

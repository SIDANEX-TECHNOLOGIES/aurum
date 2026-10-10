package com.aurum.scheme.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "scheme_plans")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchemePlan {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 50)
    private String code;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "plan_type", nullable = false, length = 30)
    private String planType; // AMOUNT_FIXED, AMOUNT_FLEXIBLE, WEIGHT_ACCUMULATION

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String metal = "GOLD"; // GOLD, SILVER

    @Column(name = "duration_months", nullable = false)
    private Integer durationMonths;

    @Column(name = "instalment_amount_paise")
    private Long instalmentAmountPaise;

    @Column(name = "min_amount_paise")
    private Long minAmountPaise;

    @Column(name = "max_amount_paise")
    private Long maxAmountPaise;

    @Column(name = "due_day_rule", length = 30)
    @Builder.Default
    private String dueDayRule = "JOIN_DATE_ANNIVERSARY"; // FIXED_DAY, JOIN_DATE_ANNIVERSARY

    @Column(name = "fixed_due_day")
    @Builder.Default
    private Integer fixedDueDay = 10;

    @Column(name = "grace_days")
    @Builder.Default
    private Integer graceDays = 7;

    @Column(name = "late_fee_rule", length = 30)
    @Builder.Default
    private String lateFeeRule = "NONE"; // NONE, FLAT_AMOUNT, PERCENTAGE_PER_MONTH

    @Column(name = "late_fee_value")
    @Builder.Default
    private Long lateFeeValue = 0L;

    @Column(name = "bonus_rule", length = 50)
    @Builder.Default
    private String bonusRule = "JEWELLER_PAYS_LAST_INSTALMENT"; // JEWELLER_PAYS_LAST_INSTALMENT, PERCENTAGE_OF_TOTAL, MAKING_CHARGE_WAIVER, NONE

    @Column(name = "bonus_value")
    @Builder.Default
    private Long bonusValue = 0L;

    @Column(name = "maturity_benefit_type", length = 30)
    @Builder.Default
    private String maturityBenefitType = "VOUCHER"; // VOUCHER, GOLD_WEIGHT, DISCOUNT_ON_MAKING

    @Column(name = "min_enrolments")
    @Builder.Default
    private Integer minEnrolments = 1;

    @Column(name = "max_enrolments")
    private Integer maxEnrolments;

    @Column(name = "joining_start_date")
    private LocalDate joiningStartDate;

    @Column(name = "joining_end_date")
    private LocalDate joiningEndDate;

    @Column(name = "terms_and_conditions", columnDefinition = "TEXT")
    private String termsAndConditions;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "branch_applicability", columnDefinition = "jsonb")
    @Builder.Default
    private String branchApplicability = "[]";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

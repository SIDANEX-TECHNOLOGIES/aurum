package com.aurum.scheme.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "scheme_enrolments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchemeEnrolment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "enrolment_number", nullable = false, length = 50)
    private String enrolmentNumber;

    @Column(name = "scheme_plan_id", nullable = false)
    private UUID schemePlanId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "branch_id")
    private UUID branchId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "maturity_date", nullable = false)
    private LocalDate maturityDate;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE, MATURED, REDEEMED, PREMATURE_CLOSURE, DEFAULTED

    @Column(name = "monthly_commitment_paise", nullable = false)
    private Long monthlyCommitmentPaise;

    @Column(name = "total_paid_paise")
    @Builder.Default
    private Long totalPaidPaise = 0L;

    @Column(name = "total_weight_grams", precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal totalWeightGrams = BigDecimal.ZERO;

    @Column(name = "bonus_earned_paise")
    @Builder.Default
    private Long bonusEarnedPaise = 0L;

    @Column(name = "nominee_name", length = 150)
    private String nomineeName;

    @Column(name = "nominee_relationship", length = 50)
    private String nomineeRelationship;

    @Column(name = "nominee_phone", length = 20)
    private String nomineePhone;

    @Column(name = "joining_fee_paise")
    @Builder.Default
    private Long joiningFeePaise = 0L;

    @Column(name = "closed_at")
    private OffsetDateTime closedAt;

    @Column(name = "closing_reason")
    private String closingReason;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

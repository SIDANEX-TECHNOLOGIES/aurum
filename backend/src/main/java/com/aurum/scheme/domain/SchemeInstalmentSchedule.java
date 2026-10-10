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
@Table(name = "scheme_instalment_schedules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchemeInstalmentSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "enrolment_id", nullable = false)
    private UUID enrolmentId;

    @Column(name = "instalment_number", nullable = false)
    private Integer instalmentNumber;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "grace_period_end_date", nullable = false)
    private LocalDate gracePeriodEndDate;

    @Column(name = "expected_amount_paise", nullable = false)
    private Long expectedAmountPaise;

    @Column(name = "paid_amount_paise")
    @Builder.Default
    private Long paidAmountPaise = 0L;

    @Column(name = "paid_weight_grams", precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal paidWeightGrams = BigDecimal.ZERO;

    @Column(name = "metal_rate_paise_per_gram")
    private Long metalRatePaisePerGram;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING"; // PENDING, PAID, OVERDUE, WAIVED, PARTIALLY_PAID

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    @Column(name = "late_fee_assessed_paise")
    @Builder.Default
    private Long lateFeeAssessedPaise = 0L;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

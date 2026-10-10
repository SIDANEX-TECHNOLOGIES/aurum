package com.aurum.scheme.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "scheme_ledger_entry")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchemeLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "enrolment_id", nullable = false)
    private UUID enrolmentId;

    @Column(name = "entry_number", nullable = false)
    private Long entryNumber;

    @Column(name = "entry_type", nullable = false, length = 30)
    private String entryType; // ENROLMENT, INSTALMENT_DUE, PAYMENT, LATE_FEE, BONUS, ADJUSTMENT, CLOSURE, REDEMPTION

    @Column(name = "amount_paise", nullable = false)
    @Builder.Default
    private Long amountPaise = 0L;

    @Column(name = "metal_weight_grams", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal metalWeightGrams = BigDecimal.ZERO;

    @Column(name = "metal_rate_paise_per_gram")
    @Builder.Default
    private Long metalRatePaisePerGram = 0L;

    @Column(name = "running_balance_paise", nullable = false)
    @Builder.Default
    private Long runningBalancePaise = 0L;

    @Column(name = "running_balance_grams", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal runningBalanceGrams = BigDecimal.ZERO;

    @Column(name = "reference_id", length = 100)
    private String referenceId;

    @Column(columnDefinition = "TEXT")
    private String narration;

    @Column(name = "actor_type", length = 20)
    @Builder.Default
    private String actorType = "SYSTEM";

    @Column(name = "actor_id")
    private UUID actorId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

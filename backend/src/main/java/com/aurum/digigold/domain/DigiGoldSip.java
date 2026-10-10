package com.aurum.digigold.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "digi_gold_sips")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DigiGoldSip {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 30)
    private String metal; // GOLD, SILVER

    @Column(name = "amount_paise", nullable = false)
    private Long amountPaise;

    @Column(nullable = false, length = 20)
    private String frequency; // DAILY, WEEKLY, MONTHLY

    @Column(nullable = false, length = 20)
    private String status; // ACTIVE, PAUSED, CANCELLED

    @Column(name = "next_run_date", nullable = false)
    private LocalDate nextRunDate;

    @Column(name = "total_invested_paise", nullable = false)
    private Long totalInvestedPaise;

    @Column(name = "total_grams_accumulated", nullable = false, precision = 12, scale = 3)
    private BigDecimal totalGramsAccumulated;

    @Column(name = "executions_count", nullable = false)
    private Integer executionsCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (updatedAt == null) updatedAt = OffsetDateTime.now();
        if (status == null) status = "ACTIVE";
        if (metal == null) metal = "GOLD";
        if (totalInvestedPaise == null) totalInvestedPaise = 0L;
        if (totalGramsAccumulated == null) totalGramsAccumulated = BigDecimal.ZERO.setScale(3);
        if (executionsCount == null) executionsCount = 0;
        if (nextRunDate == null) nextRunDate = LocalDate.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

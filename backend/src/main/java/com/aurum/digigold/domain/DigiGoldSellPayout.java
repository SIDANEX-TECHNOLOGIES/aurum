package com.aurum.digigold.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "digi_gold_sell_payouts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DigiGoldSellPayout {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 30)
    private String metal; // GOLD, SILVER

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal grams;

    @Column(name = "rate_paise_per_gram", nullable = false)
    private Long ratePaisePerGram;

    @Column(name = "amount_paise", nullable = false)
    private Long amountPaise;

    @Column(name = "payout_channel", nullable = false, length = 30)
    private String payoutChannel; // UPI, BANK_TRANSFER

    @Column(name = "payout_details", nullable = false, length = 255)
    private String payoutDetails;

    @Column(nullable = false, length = 20)
    private String status; // PENDING, APPROVED, PROCESSED, REJECTED

    @Column(name = "reference_id", length = 100)
    private String referenceId;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private OffsetDateTime reviewedAt;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (updatedAt == null) updatedAt = OffsetDateTime.now();
        if (status == null) status = "PENDING";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

package com.aurum.loyalty.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "points_ledger")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PointsLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "entry_type", nullable = false, length = 30)
    private String entryType; // EARN, REDEEM, EXPIRE, BONUS, ADJUSTMENT

    @Column(name = "points", nullable = false)
    private Long points; // Positive for credit, negative for debit

    @Column(name = "balance_after", nullable = false)
    private Long balanceAfter;

    @Column(name = "source_reference_type", length = 50)
    private String sourceReferenceType; // SCHEME_INSTALMENT, DIGI_GOLD_BUY, REFERRAL_BONUS, SIGNUP_BONUS, SCRATCH_CARD, MANUAL_ADJUSTMENT, REWARD_REDEMPTION

    @Column(name = "source_reference_id", length = 100)
    private String sourceReferenceId;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

package com.aurum.loyalty.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "customer_loyalty_accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerLoyaltyAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "current_tier_id")
    private LoyaltyTier currentTier;

    @Column(name = "total_points_balance", nullable = false)
    @Builder.Default
    private Long totalPointsBalance = 0L;

    @Column(name = "lifetime_points_earned", nullable = false)
    @Builder.Default
    private Long lifetimePointsEarned = 0L;

    @Column(name = "lifetime_points_redeemed", nullable = false)
    @Builder.Default
    private Long lifetimePointsRedeemed = 0L;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

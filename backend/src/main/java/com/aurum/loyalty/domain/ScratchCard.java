package com.aurum.loyalty.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "scratch_cards")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScratchCard {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "card_title", nullable = false, length = 150)
    private String cardTitle;

    @Column(name = "trigger_event", nullable = false, length = 50)
    private String triggerEvent; // TIMELY_INSTALMENT, REFERRAL_JOINED, DIGI_GOLD_FIRST_PURCHASE, FESTIVAL_GIFT

    @Column(name = "points_reward", nullable = false)
    @Builder.Default
    private Long pointsReward = 0L;

    @Column(name = "is_scratched", nullable = false)
    @Builder.Default
    private Boolean isScratched = false;

    @Column(name = "scratched_at")
    private OffsetDateTime scratchedAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

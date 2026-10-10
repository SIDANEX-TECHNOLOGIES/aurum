package com.aurum.loyalty.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "referral_tree")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReferralTree {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "referrer_customer_id", nullable = false)
    private UUID referrerCustomerId;

    @Column(name = "referee_customer_id", nullable = false)
    private UUID refereeCustomerId;

    @Column(name = "referral_code_used", nullable = false, length = 30)
    private String referralCodeUsed;

    @Column(name = "level", nullable = false)
    @Builder.Default
    private Integer level = 1;

    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private String status = "REGISTERED"; // REGISTERED, QUALIFIED, REWARDED

    @Column(name = "referrer_reward_points")
    @Builder.Default
    private Long referrerRewardPoints = 0L;

    @Column(name = "referee_reward_points")
    @Builder.Default
    private Long refereeRewardPoints = 0L;

    @Column(name = "qualified_at")
    private OffsetDateTime qualifiedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

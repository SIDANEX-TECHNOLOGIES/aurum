package com.aurum.loyalty.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "loyalty_tiers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoyaltyTier {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "tier_code", nullable = false, length = 30)
    private String tierCode;

    @Column(name = "tier_name", nullable = false, length = 100)
    private String tierName;

    @Column(name = "min_points_required", nullable = false)
    @Builder.Default
    private Long minPointsRequired = 0L;

    @Column(name = "points_multiplier", nullable = false, precision = 4, scale = 2)
    @Builder.Default
    private BigDecimal pointsMultiplier = BigDecimal.valueOf(1.00);

    @Column(name = "perks_description", columnDefinition = "TEXT")
    private String perksDescription;

    @Column(name = "badge_color", length = 30)
    @Builder.Default
    private String badgeColor = "#CD7F32";

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 1;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

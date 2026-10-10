package com.aurum.loyalty.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "reward_catalog")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RewardCatalog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "reward_code", nullable = false, length = 50)
    private String rewardCode;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "category", nullable = false, length = 50)
    @Builder.Default
    private String category = "VOUCHER"; // VOUCHER, GIFT_ITEM, DISCOUNT, MAKING_CHARGE_OFF

    @Column(name = "points_cost", nullable = false)
    private Long pointsCost;

    @Column(name = "reward_value_paise", nullable = false)
    @Builder.Default
    private Long rewardValuePaise = 0L;

    @Column(name = "min_bill_amount_paise", nullable = false)
    @Builder.Default
    private Long minBillAmountPaise = 0L;

    @Column(name = "validity_days", nullable = false)
    @Builder.Default
    private Integer validityDays = 30;

    @Column(name = "stock_quantity", nullable = false)
    @Builder.Default
    private Integer stockQuantity = -1; // -1 for unlimited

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

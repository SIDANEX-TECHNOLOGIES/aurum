package com.aurum.rates.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "rate_alerts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 30)
    private String metal; // GOLD, SILVER

    @Column(nullable = false, length = 20)
    private String purity; // 24K, 22K, 18K, 999

    @Column(name = "target_rate_paise", nullable = false)
    private Long targetRatePaise;

    @Column(nullable = false, length = 20)
    private String direction; // ABOVE, BELOW

    @Column(nullable = false, length = 30)
    private String channel; // IN_APP, SMS, WHATSAPP, PUSH

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "is_repeating", nullable = false)
    private Boolean isRepeating;

    @Column(name = "triggered_at")
    private OffsetDateTime triggeredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (updatedAt == null) updatedAt = OffsetDateTime.now();
        if (isActive == null) isActive = true;
        if (isRepeating == null) isRepeating = false;
        if (channel == null) channel = "IN_APP";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

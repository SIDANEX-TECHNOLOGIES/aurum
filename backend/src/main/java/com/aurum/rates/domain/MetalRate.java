package com.aurum.rates.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "metal_rates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetalRate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(nullable = false, length = 30)
    private String metal; // GOLD, SILVER, PLATINUM

    @Column(nullable = false, length = 20)
    private String purity; // 24K, 22K, 18K, 999, 925

    @Column(name = "buy_rate_paise", nullable = false)
    private Long buyRatePaise;

    @Column(name = "sell_rate_paise", nullable = false)
    private Long sellRatePaise;

    @Column(nullable = false, length = 50)
    private String source; // MANUAL, API, MOCK

    @Column(name = "effective_at", nullable = false)
    private OffsetDateTime effectiveAt;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (effectiveAt == null) effectiveAt = OffsetDateTime.now();
        if (source == null) source = "MANUAL";
    }
}

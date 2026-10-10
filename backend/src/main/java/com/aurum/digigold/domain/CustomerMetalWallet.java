package com.aurum.digigold.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "customer_metal_wallets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerMetalWallet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "gold_balance_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal goldBalanceGrams;

    @Column(name = "silver_balance_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal silverBalanceGrams;

    @Column(name = "disclaimer_accepted", nullable = false)
    private Boolean disclaimerAccepted;

    @Column(name = "disclaimer_accepted_at")
    private OffsetDateTime disclaimerAcceptedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (updatedAt == null) updatedAt = OffsetDateTime.now();
        if (goldBalanceGrams == null) goldBalanceGrams = BigDecimal.ZERO.setScale(3);
        if (silverBalanceGrams == null) silverBalanceGrams = BigDecimal.ZERO.setScale(3);
        if (disclaimerAccepted == null) disclaimerAccepted = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

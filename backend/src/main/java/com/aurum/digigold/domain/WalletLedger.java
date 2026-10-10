package com.aurum.digigold.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "wallet_ledger")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 30)
    private String metal; // GOLD, SILVER

    @Column(name = "entry_type", nullable = false, length = 30)
    private String entryType; // BUY, SELL, SIP, BONUS, DELIVERY, TRANSFER_IN, TRANSFER_OUT

    @Column(name = "amount_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal amountGrams; // positive for credit, negative for debit

    @Column(name = "rate_paise_per_gram", nullable = false)
    private Long ratePaisePerGram;

    @Column(name = "total_paise", nullable = false)
    private Long totalPaise;

    @Column(name = "balance_after_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal balanceAfterGrams;

    @Column(name = "reference_id", length = 100)
    private String referenceId;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }
}

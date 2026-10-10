package com.aurum.agent.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "agent_collections", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"tenant_id", "idempotency_key"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentCollection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "collection_type", nullable = false, length = 30)
    private String collectionType; // SCHEME_INSTALMENT, DIGI_GOLD_TOPUP

    @Column(name = "enrolment_id")
    private UUID enrolmentId;

    @Column(name = "instalment_number")
    private Integer instalmentNumber;

    @Column(name = "payment_mode", nullable = false, length = 20)
    private String paymentMode; // CASH, UPI_QR, CHEQUE

    @Column(name = "amount_paise", nullable = false)
    private Long amountPaise;

    @Column(name = "metal_grams", precision = 12, scale = 3)
    private BigDecimal metalGrams;

    @Column(name = "rate_paise_per_gram")
    private Long ratePaisePerGram;

    @Column(name = "receipt_number", nullable = false, length = 64)
    private String receiptNumber;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "cheque_number", length = 50)
    private String chequeNumber;

    @Column(name = "cheque_bank", length = 100)
    private String chequeBank;

    @Column(name = "handover_id")
    private UUID handoverId;

    @Column(name = "synced_at", nullable = false)
    private OffsetDateTime syncedAt;

    @Column(name = "collected_at", nullable = false)
    private OffsetDateTime collectedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (syncedAt == null) syncedAt = OffsetDateTime.now();
        if (collectedAt == null) collectedAt = OffsetDateTime.now();
    }
}

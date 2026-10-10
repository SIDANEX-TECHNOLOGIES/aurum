package com.aurum.agent.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "agent_cash_handovers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentCashHandover {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Column(name = "handover_date", nullable = false)
    private LocalDate handoverDate;

    @Column(name = "total_collected_cash_paise", nullable = false)
    private Long totalCollectedCashPaise;

    @Column(name = "total_collected_upi_paise", nullable = false)
    private Long totalCollectedUpiPaise;

    @Column(name = "total_collected_cheque_paise", nullable = false)
    private Long totalCollectedChequePaise;

    @Column(name = "cash_handed_over_paise", nullable = false)
    private Long cashHandedOverPaise;

    @Column(name = "variance_paise", nullable = false)
    private Long variancePaise;

    @Column(nullable = false, length = 20)
    private String status; // PENDING, APPROVED, DISPUTED

    @Column(name = "cashier_id")
    private UUID cashierId;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Column(columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (updatedAt == null) updatedAt = OffsetDateTime.now();
        if (status == null) status = "PENDING";
        if (variancePaise == null) variancePaise = 0L;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

package com.aurum.agent.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "agent_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "staff_id", nullable = false)
    private UUID staffId;

    @Column(name = "assigned_area", length = 100)
    private String assignedArea;

    @Column(name = "daily_target_paise", nullable = false)
    private Long dailyTargetPaise;

    @Column(name = "commission_rate_bps", nullable = false)
    private Integer commissionRateBps;

    @Column(name = "cash_in_hand_paise", nullable = false)
    private Long cashInHandPaise;

    @Column(nullable = false)
    private Boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (updatedAt == null) updatedAt = OffsetDateTime.now();
        if (active == null) active = true;
        if (dailyTargetPaise == null) dailyTargetPaise = 5000000L;
        if (commissionRateBps == null) commissionRateBps = 100;
        if (cashInHandPaise == null) cashInHandPaise = 0L;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

package com.aurum.agent.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "agent_collection_visits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentCollectionVisit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "visit_status", nullable = false, length = 30)
    private String visitStatus; // VISITED_COLLECTED, NOT_AVAILABLE, PROMISE_TO_PAY, REFUSED

    @Column(name = "promise_date")
    private LocalDate promiseDate;

    @Column(columnDefinition = "TEXT")
    private String remarks;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "visited_at", nullable = false)
    private OffsetDateTime visitedAt;

    @PrePersist
    protected void onCreate() {
        if (visitedAt == null) visitedAt = OffsetDateTime.now();
    }
}

package com.aurum.insights.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "saved_insights")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "category", nullable = false, length = 50)
    private String category; // SCHEMES, SALES, INVENTORY, RISK, MARKETING

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    @Column(name = "evidence_metrics")
    private String evidenceMetrics;

    @Column(name = "priority", nullable = false, length = 20)
    @Builder.Default
    private String priority = "MEDIUM"; // HIGH, MEDIUM, LOW

    @Column(name = "action_type", nullable = false, length = 100)
    private String actionType; // BROADCAST_CAMPAIGN, STOCK_REORDER, COLLECTION_FOLLOWUP, PROMOTIONAL_OFFER

    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    @Column(name = "action_payload")
    private String actionPayload;

    @Column(name = "status", nullable = false, length = 50)
    @Builder.Default
    private String status = "NEW"; // NEW, ACTED_UPON, DISMISSED

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}

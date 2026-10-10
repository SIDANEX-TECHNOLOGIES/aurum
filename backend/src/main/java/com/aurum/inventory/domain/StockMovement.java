package com.aurum.inventory.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "stock_movements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "stock_item_id", nullable = false)
    private UUID stockItemId;

    @Column(name = "branch_id")
    private UUID branchId;

    @Column(name = "movement_type", nullable = false, length = 30)
    private String movementType; // PURCHASE_INWARD, SALE_OUTWARD, BRANCH_TRANSFER, ADJUSTMENT, RETURN, REPAIR_OUT, REPAIR_IN

    @Column(name = "net_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal netWeightGrams;

    @Column(name = "quantity", nullable = false)
    @Builder.Default
    private Integer quantity = 1;

    @Column(name = "reference_type", length = 50)
    private String referenceType; // INVOICE, TRANSFER, AUDIT, MANUAL

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

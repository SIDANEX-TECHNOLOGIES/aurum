package com.aurum.inventory.domain;

import com.aurum.catalog.domain.Product;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "stock_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "branch_id")
    private UUID branchId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(name = "tag_no", nullable = false, length = 50)
    private String tagNo;

    @Column(name = "rfid_epc", length = 100)
    private String rfidEpc;

    @Column(name = "huid", length = 20)
    private String huid; // Hallmark Unique ID (e.g. 'HUID91')

    @Column(nullable = false, length = 20)
    private String metal; // GOLD, SILVER, PLATINUM

    @Column(nullable = false, length = 30)
    private String purity; // 22K, 24K, 18K, 999

    @Column(name = "gross_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal grossWeightGrams;

    @Column(name = "stone_weight_grams", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal stoneWeightGrams = BigDecimal.ZERO;

    @Column(name = "net_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal netWeightGrams;

    @Column(name = "stone_price_paise", nullable = false)
    @Builder.Default
    private Long stonePricePaise = 0L;

    @Column(name = "making_charge_type", nullable = false, length = 30)
    @Builder.Default
    private String makingChargeType = "PERCENTAGE"; // PERCENTAGE, PER_GRAM, FLAT_AMOUNT

    @Column(name = "making_charge_value", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal makingChargeValue = new BigDecimal("12.00");

    @Column(name = "cost_price_paise", nullable = false)
    @Builder.Default
    private Long costPricePaise = 0L;

    @Column(name = "location_counter", length = 50)
    @Builder.Default
    private String locationCounter = "MAIN_COUNTER";

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "IN_STOCK"; // IN_STOCK, SOLD, RESERVED, ON_APPROVAL, REPAIR, IN_TRANSIT

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

package com.aurum.catalog.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "slug", nullable = false, length = 250)
    private String slug;

    @Column(name = "sku", nullable = false, length = 100)
    private String sku;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "metal", nullable = false, length = 20)
    private String metal; // GOLD, SILVER, PLATINUM

    @Column(name = "purity", nullable = false, length = 20)
    private String purity; // 24K, 22K, 18K, 999, 925

    @Column(name = "gross_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal grossWeightGrams;

    @Column(name = "net_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal netWeightGrams;

    @Column(name = "stone_weight_grams", precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal stoneWeightGrams = BigDecimal.ZERO;

    @Column(name = "stone_price_paise", nullable = false)
    @Builder.Default
    private Long stonePricePaise = 0L;

    @Column(name = "making_charge_type", nullable = false, length = 20)
    @Builder.Default
    private String makingChargeType = "PERCENTAGE"; // PERCENTAGE, FLAT, PER_GRAM

    @Column(name = "making_charge_value", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal makingChargeValue = BigDecimal.valueOf(12.00);

    @Column(name = "huid_hallmark_no", length = 50)
    private String huidHallmarkNo;

    @Column(name = "stock_quantity", nullable = false)
    @Builder.Default
    private Integer stockQuantity = 1;

    @Column(name = "is_featured", nullable = false)
    @Builder.Default
    private Boolean isFeatured = false;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

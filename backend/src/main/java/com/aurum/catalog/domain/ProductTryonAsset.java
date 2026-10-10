package com.aurum.catalog.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "product_tryon_assets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductTryonAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "anchor_type", nullable = false, length = 30)
    private String anchorType; // EARRING, NECKLACE, RING, BANGLE, NOSE_PIN, MAANG_TIKKA

    @Column(name = "asset_url", nullable = false, length = 500)
    private String assetUrl;

    @Column(name = "scale_factor", precision = 6, scale = 3)
    @Builder.Default
    private BigDecimal scaleFactor = BigDecimal.valueOf(1.000);

    @Column(name = "offset_x", precision = 6, scale = 3)
    @Builder.Default
    private BigDecimal offsetX = BigDecimal.ZERO;

    @Column(name = "offset_y", precision = 6, scale = 3)
    @Builder.Default
    private BigDecimal offsetY = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

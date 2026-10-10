package com.aurum.invoice.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "invoice_old_gold_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceOldGoldItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(name = "item_description", nullable = false, length = 150)
    private String itemDescription;

    @Column(name = "gross_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal grossWeightGrams;

    @Column(name = "purity_assessed", nullable = false, length = 30)
    @Builder.Default
    private String purityAssessed = "22K";

    @Column(name = "melting_loss_percent", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal meltingLossPercent = new BigDecimal("2.00");

    @Column(name = "net_pure_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal netPureWeightGrams;

    @Column(name = "buy_rate_paise_per_gram", nullable = false)
    private Long buyRatePaisePerGram;

    @Column(name = "exchange_value_paise", nullable = false)
    private Long exchangeValuePaise;

    @Column(columnDefinition = "TEXT")
    private String remarks;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

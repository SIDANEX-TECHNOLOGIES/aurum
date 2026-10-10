package com.aurum.invoice.domain;

import com.aurum.inventory.domain.StockItem;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "invoice_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_item_id")
    private StockItem stockItem;

    @Column(name = "item_description", nullable = false, length = 200)
    private String itemDescription;

    @Column(name = "hsn_code", nullable = false, length = 20)
    @Builder.Default
    private String hsnCode = "7113"; // 7113: Precious metal jewellery, 7118: Coins

    @Column(name = "tag_no", length = 50)
    private String tagNo;

    @Column(name = "huid", length = 20)
    private String huid;

    @Column(nullable = false, length = 20)
    private String metal;

    @Column(nullable = false, length = 30)
    private String purity;

    @Column(name = "gross_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal grossWeightGrams;

    @Column(name = "net_weight_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal netWeightGrams;

    @Column(name = "rate_paise_per_gram", nullable = false)
    private Long ratePaisePerGram;

    @Column(name = "metal_value_paise", nullable = false)
    private Long metalValuePaise;

    @Column(name = "making_charge_paise", nullable = false)
    @Builder.Default
    private Long makingChargePaise = 0L;

    @Column(name = "stone_price_paise", nullable = false)
    @Builder.Default
    private Long stonePricePaise = 0L;

    @Column(name = "taxable_value_paise", nullable = false)
    private Long taxableValuePaise;

    @Column(name = "gst_rate_percent", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal gstRatePercent = new BigDecimal("3.00");

    @Column(name = "gst_paise", nullable = false)
    private Long gstPaise;

    @Column(name = "total_item_paise", nullable = false)
    private Long totalItemPaise;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

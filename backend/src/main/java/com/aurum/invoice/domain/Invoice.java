package com.aurum.invoice.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "invoices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "branch_id")
    private UUID branchId;

    @Column(name = "invoice_number", nullable = false, length = 60)
    private String invoiceNumber;

    @Column(name = "invoice_date", nullable = false)
    private LocalDate invoiceDate;

    @Column(name = "financial_year", nullable = false, length = 10)
    private String financialYear;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Column(name = "customer_phone", nullable = false, length = 20)
    private String customerPhone;

    @Column(name = "customer_address", columnDefinition = "TEXT")
    private String customerAddress;

    @Column(name = "customer_state_code", nullable = false, length = 5)
    @Builder.Default
    private String customerStateCode = "33"; // Tamil Nadu

    @Column(name = "customer_gstin", length = 20)
    private String customerGstin;

    @Column(name = "store_state_code", nullable = false, length = 5)
    @Builder.Default
    private String storeStateCode = "33";

    @Column(name = "is_interstate", nullable = false)
    @Builder.Default
    private Boolean isInterstate = false;

    @Column(name = "gross_metal_value_paise", nullable = false)
    @Builder.Default
    private Long grossMetalValuePaise = 0L;

    @Column(name = "total_making_charges_paise", nullable = false)
    @Builder.Default
    private Long totalMakingChargesPaise = 0L;

    @Column(name = "total_stone_value_paise", nullable = false)
    @Builder.Default
    private Long totalStoneValuePaise = 0L;

    @Column(name = "discount_paise", nullable = false)
    @Builder.Default
    private Long discountPaise = 0L;

    @Column(name = "taxable_amount_paise", nullable = false)
    @Builder.Default
    private Long taxableAmountPaise = 0L;

    @Column(name = "cgst_rate_percent", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal cgstRatePercent = new BigDecimal("1.50");

    @Column(name = "cgst_paise", nullable = false)
    @Builder.Default
    private Long cgstPaise = 0L;

    @Column(name = "sgst_rate_percent", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal sgstRatePercent = new BigDecimal("1.50");

    @Column(name = "sgst_paise", nullable = false)
    @Builder.Default
    private Long sgstPaise = 0L;

    @Column(name = "igst_rate_percent", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal igstRatePercent = BigDecimal.ZERO;

    @Column(name = "igst_paise", nullable = false)
    @Builder.Default
    private Long igstPaise = 0L;

    @Column(name = "total_gst_paise", nullable = false)
    @Builder.Default
    private Long totalGstPaise = 0L;

    @Column(name = "round_off_paise", nullable = false)
    @Builder.Default
    private Long roundOffPaise = 0L;

    @Column(name = "net_invoice_amount_paise", nullable = false)
    @Builder.Default
    private Long netInvoiceAmountPaise = 0L;

    @Column(name = "old_gold_exchange_value_paise", nullable = false)
    @Builder.Default
    private Long oldGoldExchangeValuePaise = 0L;

    @Column(name = "scheme_voucher_redemption_paise", nullable = false)
    @Builder.Default
    private Long schemeVoucherRedemptionPaise = 0L;

    @Column(name = "scheme_voucher_code", length = 50)
    private String schemeVoucherCode;

    @Column(name = "loyalty_discount_paise", nullable = false)
    @Builder.Default
    private Long loyaltyDiscountPaise = 0L;

    @Column(name = "final_cash_card_upi_paid_paise", nullable = false)
    @Builder.Default
    private Long finalCashCardUpiPaidPaise = 0L;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "GENERATED"; // GENERATED, CANCELLED, AMENDED

    @Column(name = "created_by")
    private UUID createdBy;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<InvoiceItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<InvoiceOldGoldItem> oldGoldItems = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<InvoicePayment> payments = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

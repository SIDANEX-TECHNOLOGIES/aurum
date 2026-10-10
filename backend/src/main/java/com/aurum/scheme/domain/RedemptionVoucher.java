package com.aurum.scheme.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "redemption_vouchers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RedemptionVoucher {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "voucher_code", nullable = false, length = 50)
    private String voucherCode;

    @Column(name = "enrolment_id", nullable = false)
    private UUID enrolmentId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "benefit_type", nullable = false, length = 30)
    private String benefitType; // VOUCHER, GOLD_WEIGHT, DISCOUNT_ON_MAKING

    @Column(name = "voucher_amount_paise")
    @Builder.Default
    private Long voucherAmountPaise = 0L;

    @Column(name = "gold_weight_grams", precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal goldWeightGrams = BigDecimal.ZERO;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "PENDING_APPROVAL"; // PENDING_APPROVAL, ACTIVE, CONSUMED, EXPIRED, CANCELLED

    @Column(name = "qr_verification_token", nullable = false, length = 100)
    private String qrVerificationToken;

    @Column(name = "requested_fulfillment", length = 30)
    @Builder.Default
    private String requestedFulfillment = "STORE_PICKUP"; // STORE_PICKUP, HOME_DELIVERY, DIGITAL_VOUCHER

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Column(name = "consumed_at")
    private OffsetDateTime consumedAt;

    @Column(name = "consumed_at_branch_id")
    private UUID consumedAtBranchId;

    @Column(name = "consumed_by_staff_id")
    private UUID consumedByStaffId;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

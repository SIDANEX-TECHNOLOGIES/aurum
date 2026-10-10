package com.aurum.order.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "order_number", nullable = false, length = 50)
    private String orderNumber;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private String status = "PLACED"; // PLACED, CONFIRMED, PACKED, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED, RETURNED

    @Column(name = "payment_status", nullable = false, length = 30)
    @Builder.Default
    private String paymentStatus = "PENDING"; // PENDING, PAID, REFUNDED, FAILED

    @Column(name = "payment_id")
    private UUID paymentId;

    @Column(name = "scheme_voucher_id")
    private UUID schemeVoucherId;

    @Column(name = "metal_amount_paise", nullable = false)
    private Long metalAmountPaise;

    @Column(name = "making_charge_paise", nullable = false)
    private Long makingChargePaise;

    @Column(name = "stone_amount_paise", nullable = false)
    @Builder.Default
    private Long stoneAmountPaise = 0L;

    @Column(name = "subtotal_paise", nullable = false)
    private Long subtotalPaise;

    @Column(name = "gst_paise", nullable = false)
    private Long gstPaise; // 3% GST

    @Column(name = "shipping_paise", nullable = false)
    @Builder.Default
    private Long shippingPaise = 0L;

    @Column(name = "discount_paise", nullable = false)
    @Builder.Default
    private Long discountPaise = 0L;

    @Column(name = "total_payable_paise", nullable = false)
    private Long totalPayablePaise;

    @Column(name = "shipping_name", nullable = false, length = 150)
    private String shippingName;

    @Column(name = "shipping_phone", nullable = false, length = 20)
    private String shippingPhone;

    @Column(name = "shipping_address", nullable = false, columnDefinition = "TEXT")
    private String shippingAddress;

    @Column(name = "shipping_pincode", nullable = false, length = 20)
    private String shippingPincode;

    @Column(name = "awb_number", length = 100)
    private String awbNumber;

    @Column(name = "courier_partner", length = 50)
    private String courierPartner;

    @Column(name = "cancellation_reason", length = 255)
    private String cancellationReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

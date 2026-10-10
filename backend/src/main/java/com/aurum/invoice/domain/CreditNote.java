package com.aurum.invoice.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "credit_notes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditNote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "branch_id")
    private UUID branchId;

    @Column(name = "credit_note_number", nullable = false, length = 60)
    private String creditNoteNumber;

    @Column(name = "original_invoice_id", nullable = false)
    private UUID originalInvoiceId;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(nullable = false, length = 50)
    private String reason; // CUSTOMER_RETURN, DEFECT_EXCHANGE, BILLING_CORRECTION

    @Column(name = "refund_amount_paise", nullable = false)
    private Long refundAmountPaise;

    @Column(name = "refund_mode", nullable = false, length = 30)
    @Builder.Default
    private String refundMode = "STORE_CREDIT_VOUCHER"; // STORE_CREDIT_VOUCHER, CASH, UPI, BANK_TRANSFER

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ISSUED";

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

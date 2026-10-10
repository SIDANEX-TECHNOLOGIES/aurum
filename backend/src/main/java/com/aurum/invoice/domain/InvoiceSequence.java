package com.aurum.invoice.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "invoice_sequences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceSequence {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "financial_year", nullable = false, length = 10)
    private String financialYear; // e.g. '2026-27'

    @Column(name = "sequence_type", nullable = false, length = 20)
    @Builder.Default
    private String sequenceType = "TAX_INVOICE"; // TAX_INVOICE, CREDIT_NOTE

    @Column(name = "last_sequence_number", nullable = false)
    @Builder.Default
    private Long lastSequenceNumber = 0L;
}

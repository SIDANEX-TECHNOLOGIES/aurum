package com.aurum.invoice.repo;

import com.aurum.invoice.domain.CreditNote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CreditNoteRepository extends JpaRepository<CreditNote, UUID> {

    Optional<CreditNote> findByTenantIdAndCreditNoteNumber(UUID tenantId, String creditNoteNumber);

    List<CreditNote> findByTenantIdAndOriginalInvoiceId(UUID tenantId, UUID originalInvoiceId);

    Page<CreditNote> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);
}

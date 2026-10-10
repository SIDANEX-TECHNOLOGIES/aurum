package com.aurum.invoice.repo;

import com.aurum.invoice.domain.Invoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByTenantIdAndInvoiceNumber(UUID tenantId, String invoiceNumber);

    List<Invoice> findByTenantId(UUID tenantId);

    Page<Invoice> findByTenantId(UUID tenantId, Pageable pageable);

    Page<Invoice> findByTenantIdAndStatus(UUID tenantId, String status, Pageable pageable);

    Page<Invoice> findByTenantIdAndInvoiceDateBetween(UUID tenantId, LocalDate startDate, LocalDate endDate, Pageable pageable);

    Page<Invoice> findByTenantIdAndCustomerId(UUID tenantId, UUID customerId, Pageable pageable);

    boolean existsByTenantIdAndInvoiceNumber(UUID tenantId, String invoiceNumber);
}

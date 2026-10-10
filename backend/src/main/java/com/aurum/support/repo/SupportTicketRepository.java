package com.aurum.support.repo;

import com.aurum.support.domain.SupportTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupportTicketRepository extends JpaRepository<SupportTicket, UUID> {
    Optional<SupportTicket> findByTenantIdAndId(UUID tenantId, UUID id);
    Optional<SupportTicket> findByTenantIdAndTicketNumber(UUID tenantId, String ticketNumber);
    List<SupportTicket> findByTenantId(UUID tenantId);
    Page<SupportTicket> findByTenantId(UUID tenantId, Pageable pageable);
    Page<SupportTicket> findByTenantIdAndStatus(UUID tenantId, String status, Pageable pageable);
    List<SupportTicket> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);
    long countByTenantId(UUID tenantId);
    long countByTenantIdAndStatus(UUID tenantId, String status);
}

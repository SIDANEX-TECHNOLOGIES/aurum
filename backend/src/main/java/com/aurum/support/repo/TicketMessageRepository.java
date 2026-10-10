package com.aurum.support.repo;

import com.aurum.support.domain.TicketMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketMessageRepository extends JpaRepository<TicketMessage, UUID> {
    List<TicketMessage> findByTenantIdAndTicketIdOrderByCreatedAtAsc(UUID tenantId, UUID ticketId);
}

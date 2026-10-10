package com.aurum.agent.repo;

import com.aurum.agent.domain.AgentCashHandover;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AgentCashHandoverRepository extends JpaRepository<AgentCashHandover, UUID> {

    List<AgentCashHandover> findByTenantIdAndAgentIdOrderByHandoverDateDesc(UUID tenantId, UUID agentId);

    Optional<AgentCashHandover> findByTenantIdAndAgentIdAndHandoverDate(UUID tenantId, UUID agentId, LocalDate date);

    Page<AgentCashHandover> findByTenantIdAndStatusOrderByCreatedAtDesc(UUID tenantId, String status, Pageable pageable);

    Page<AgentCashHandover> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);
}

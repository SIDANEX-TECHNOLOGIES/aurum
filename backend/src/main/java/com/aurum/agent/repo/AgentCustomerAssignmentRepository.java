package com.aurum.agent.repo;

import com.aurum.agent.domain.AgentCustomerAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AgentCustomerAssignmentRepository extends JpaRepository<AgentCustomerAssignment, UUID> {

    List<AgentCustomerAssignment> findByTenantIdAndAgentIdAndActiveTrueOrderByRouteOrderAsc(UUID tenantId, UUID agentId);
}

package com.aurum.agent.repo;

import com.aurum.agent.domain.AgentCollectionVisit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AgentCollectionVisitRepository extends JpaRepository<AgentCollectionVisit, UUID> {

    List<AgentCollectionVisit> findByTenantIdAndAgentIdOrderByVisitedAtDesc(UUID tenantId, UUID agentId);
}

package com.aurum.agent.repo;

import com.aurum.agent.domain.AgentCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AgentCollectionRepository extends JpaRepository<AgentCollection, UUID> {

    Optional<AgentCollection> findByTenantIdAndIdempotencyKey(UUID tenantId, String idempotencyKey);

    List<AgentCollection> findByTenantIdAndAgentIdAndCollectedAtBetweenOrderByCollectedAtDesc(
            UUID tenantId, UUID agentId, OffsetDateTime start, OffsetDateTime end
    );

    List<AgentCollection> findByTenantIdAndAgentIdAndHandoverIdIsNull(UUID tenantId, UUID agentId);
}

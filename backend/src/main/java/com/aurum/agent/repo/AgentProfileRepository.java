package com.aurum.agent.repo;

import com.aurum.agent.domain.AgentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AgentProfileRepository extends JpaRepository<AgentProfile, UUID> {

    Optional<AgentProfile> findByTenantIdAndStaffId(UUID tenantId, UUID staffId);

    Optional<AgentProfile> findByTenantIdAndId(UUID tenantId, UUID id);
}

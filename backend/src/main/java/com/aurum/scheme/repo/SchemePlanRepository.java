package com.aurum.scheme.repo;

import com.aurum.scheme.domain.SchemePlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SchemePlanRepository extends JpaRepository<SchemePlan, UUID> {

    List<SchemePlan> findByTenantIdAndActiveTrue(UUID tenantId);

    List<SchemePlan> findByTenantId(UUID tenantId);

    Optional<SchemePlan> findByTenantIdAndCode(UUID tenantId, String code);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);
}

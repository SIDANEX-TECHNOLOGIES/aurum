package com.aurum.tenant.repo;

import com.aurum.tenant.domain.FeatureKey;
import com.aurum.tenant.domain.TenantFeature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantFeatureRepository extends JpaRepository<TenantFeature, UUID> {
    Optional<TenantFeature> findByTenantIdAndFeatureKey(UUID tenantId, FeatureKey featureKey);
    List<TenantFeature> findByTenantId(UUID tenantId);
}

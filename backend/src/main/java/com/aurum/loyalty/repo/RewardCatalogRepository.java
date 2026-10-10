package com.aurum.loyalty.repo;

import com.aurum.loyalty.domain.RewardCatalog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RewardCatalogRepository extends JpaRepository<RewardCatalog, UUID> {
    List<RewardCatalog> findByTenantIdAndIsActiveTrueOrderByPointsCostAsc(UUID tenantId);
    List<RewardCatalog> findByTenantIdOrderByPointsCostAsc(UUID tenantId);
    Optional<RewardCatalog> findByTenantIdAndRewardCode(UUID tenantId, String rewardCode);
    Optional<RewardCatalog> findByTenantIdAndId(UUID tenantId, UUID id);
}

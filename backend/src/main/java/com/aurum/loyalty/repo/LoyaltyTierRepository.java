package com.aurum.loyalty.repo;

import com.aurum.loyalty.domain.LoyaltyTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LoyaltyTierRepository extends JpaRepository<LoyaltyTier, UUID> {
    List<LoyaltyTier> findByTenantIdOrderByDisplayOrderAsc(UUID tenantId);
    Optional<LoyaltyTier> findByTenantIdAndTierCode(UUID tenantId, String tierCode);
    Optional<LoyaltyTier> findByTenantIdAndId(UUID tenantId, UUID id);
}

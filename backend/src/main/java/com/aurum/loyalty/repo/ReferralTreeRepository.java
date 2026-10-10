package com.aurum.loyalty.repo;

import com.aurum.loyalty.domain.ReferralTree;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReferralTreeRepository extends JpaRepository<ReferralTree, UUID> {
    List<ReferralTree> findByTenantIdAndReferrerCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID referrerCustomerId);
    Optional<ReferralTree> findByTenantIdAndRefereeCustomerId(UUID tenantId, UUID refereeCustomerId);
    long countByTenantIdAndReferrerCustomerId(UUID tenantId, UUID referrerCustomerId);
    long countByTenantIdAndReferrerCustomerIdAndStatus(UUID tenantId, UUID referrerCustomerId, String status);
}

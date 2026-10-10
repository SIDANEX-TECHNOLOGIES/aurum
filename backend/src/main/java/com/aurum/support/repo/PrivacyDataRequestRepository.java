package com.aurum.support.repo;

import com.aurum.support.domain.PrivacyDataRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PrivacyDataRequestRepository extends JpaRepository<PrivacyDataRequest, UUID> {
    List<PrivacyDataRequest> findByTenantIdOrderByRequestedAtDesc(UUID tenantId);
    List<PrivacyDataRequest> findByTenantIdAndCustomerIdOrderByRequestedAtDesc(UUID tenantId, UUID customerId);
    Optional<PrivacyDataRequest> findByTenantIdAndId(UUID tenantId, UUID id);
}

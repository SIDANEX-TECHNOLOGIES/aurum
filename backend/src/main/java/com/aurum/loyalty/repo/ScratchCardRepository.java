package com.aurum.loyalty.repo;

import com.aurum.loyalty.domain.ScratchCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ScratchCardRepository extends JpaRepository<ScratchCard, UUID> {
    List<ScratchCard> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);
    List<ScratchCard> findByTenantIdAndCustomerIdAndIsScratchedFalseOrderByCreatedAtDesc(UUID tenantId, UUID customerId);
    Optional<ScratchCard> findByTenantIdAndId(UUID tenantId, UUID id);
    long countByTenantIdAndCustomerIdAndIsScratchedFalse(UUID tenantId, UUID customerId);
}

package com.aurum.loyalty.repo;

import com.aurum.loyalty.domain.PointsLedger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PointsLedgerRepository extends JpaRepository<PointsLedger, UUID> {
    List<PointsLedger> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);
    Page<PointsLedger> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId, Pageable pageable);
    Page<PointsLedger> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);
}

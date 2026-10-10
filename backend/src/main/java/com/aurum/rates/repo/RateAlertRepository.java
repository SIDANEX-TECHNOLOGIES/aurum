package com.aurum.rates.repo;

import com.aurum.rates.domain.RateAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RateAlertRepository extends JpaRepository<RateAlert, UUID> {

    List<RateAlert> findByTenantIdAndCustomerIdAndIsActiveTrueOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    List<RateAlert> findByTenantIdAndIsActiveTrue(UUID tenantId);
}

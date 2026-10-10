package com.aurum.customer.repo;

import com.aurum.customer.domain.CustomerKyc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerKycRepository extends JpaRepository<CustomerKyc, UUID> {

    Optional<CustomerKyc> findByTenantIdAndCustomerId(UUID tenantId, UUID customerId);

    Page<CustomerKyc> findByTenantIdAndKycStatus(UUID tenantId, String kycStatus, Pageable pageable);

    long countByTenantIdAndKycStatus(UUID tenantId, String kycStatus);
}

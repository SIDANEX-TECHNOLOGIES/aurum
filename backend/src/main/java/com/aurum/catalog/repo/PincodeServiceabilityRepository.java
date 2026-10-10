package com.aurum.catalog.repo;

import com.aurum.catalog.domain.PincodeServiceability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PincodeServiceabilityRepository extends JpaRepository<PincodeServiceability, UUID> {
    Optional<PincodeServiceability> findByTenantIdAndPincode(UUID tenantId, String pincode);
}

package com.aurum.staff.repo;

import com.aurum.staff.domain.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BranchRepository extends JpaRepository<Branch, UUID> {
    List<Branch> findByTenantId(UUID tenantId);
    Optional<Branch> findByTenantIdAndCode(UUID tenantId, String code);
    Optional<Branch> findByTenantIdAndIsHeadOfficeTrue(UUID tenantId);
}

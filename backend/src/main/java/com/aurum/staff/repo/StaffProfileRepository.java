package com.aurum.staff.repo;

import com.aurum.staff.domain.StaffProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StaffProfileRepository extends JpaRepository<StaffProfile, UUID> {
    List<StaffProfile> findByTenantId(UUID tenantId);
    Optional<StaffProfile> findByTenantIdAndPhone(UUID tenantId, String phone);
    Optional<StaffProfile> findByTenantIdAndCode(UUID tenantId, String code);
    Optional<StaffProfile> findByTenantIdAndEmail(UUID tenantId, String email);
}

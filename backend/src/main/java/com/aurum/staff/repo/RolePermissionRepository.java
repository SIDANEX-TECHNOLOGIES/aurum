package com.aurum.staff.repo;

import com.aurum.staff.domain.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {
    List<RolePermission> findByTenantIdAndRoleId(UUID tenantId, UUID roleId);
    void deleteByRoleId(UUID roleId);
}

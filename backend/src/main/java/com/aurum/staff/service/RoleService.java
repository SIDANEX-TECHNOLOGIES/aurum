package com.aurum.staff.service;

import com.aurum.common.context.TenantContext;
import com.aurum.staff.api.StaffDtos.*;
import com.aurum.staff.domain.Role;
import com.aurum.staff.domain.RolePermission;
import com.aurum.staff.repo.RolePermissionRepository;
import com.aurum.staff.repo.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    @Transactional(readOnly = true)
    public List<RoleDto> listRoles() {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) return List.of();

        return roleRepository.findByTenantId(tenantId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public RoleDto updateRolePermissions(UUID roleId, UpdatePermissionsRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        Role role = roleRepository.findById(roleId)
                .filter(r -> tenantId == null || r.getTenantId().equals(tenantId))
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));

        rolePermissionRepository.deleteByRoleId(roleId);

        Set<RolePermission> newPermissions = new HashSet<>();
        if (request.getPermissions() != null) {
            for (String p : request.getPermissions()) {
                RolePermission rp = RolePermission.builder()
                        .tenantId(role.getTenantId())
                        .role(role)
                        .permission(p)
                        .build();
                newPermissions.add(rolePermissionRepository.save(rp));
            }
        }
        role.setPermissions(newPermissions);
        return toDto(role);
    }

    private RoleDto toDto(Role r) {
        List<String> perms = r.getPermissions() != null
                ? r.getPermissions().stream().map(RolePermission::getPermission).sorted().toList()
                : List.of();

        return RoleDto.builder()
                .id(r.getId())
                .name(r.getName())
                .description(r.getDescription())
                .isSystem(r.isSystem())
                .permissions(perms)
                .build();
    }
}

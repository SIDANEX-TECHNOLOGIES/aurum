package com.aurum.staff.service;

import com.aurum.audit.service.AuditService;
import com.aurum.common.context.TenantContext;
import com.aurum.staff.api.StaffDtos.*;
import com.aurum.staff.domain.Branch;
import com.aurum.staff.domain.Role;
import com.aurum.staff.domain.StaffProfile;
import com.aurum.staff.repo.BranchRepository;
import com.aurum.staff.repo.RoleRepository;
import com.aurum.staff.repo.StaffProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class StaffService {

    private final StaffProfileRepository staffRepository;
    private final BranchRepository branchRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<StaffDto> listStaff() {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) return List.of();

        Map<UUID, String> branchNames = new HashMap<>();
        branchRepository.findByTenantId(tenantId)
                .forEach(b -> branchNames.put(b.getId(), b.getName()));

        return staffRepository.findByTenantId(tenantId).stream()
                .map(s -> toDto(s, branchNames.get(s.getBranchId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<StaffDto> getStaffById(UUID staffId) {
        UUID tenantId = TenantContext.getTenantId();
        return staffRepository.findById(staffId)
                .filter(s -> tenantId == null || s.getTenantId().equals(tenantId))
                .map(s -> {
                    String branchName = s.getBranchId() != null
                            ? branchRepository.findById(s.getBranchId()).map(Branch::getName).orElse(null)
                            : null;
                    return toDto(s, branchName);
                });
    }

    @Transactional
    public StaffDto createStaff(CreateStaffRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new IllegalStateException("Tenant context not set");
        }

        if (staffRepository.findByTenantIdAndCode(tenantId, request.getCode()).isPresent()) {
            throw new IllegalArgumentException("Staff code '" + request.getCode() + "' already exists");
        }
        if (staffRepository.findByTenantIdAndPhone(tenantId, request.getPhone()).isPresent()) {
            throw new IllegalArgumentException("Phone number '" + request.getPhone() + "' already registered for another staff");
        }

        Set<Role> roles = new HashSet<>();
        if (request.getRoles() != null) {
            for (String roleName : request.getRoles()) {
                roleRepository.findByTenantIdAndName(tenantId, roleName)
                        .ifPresent(roles::add);
            }
        }

        StaffProfile staff = StaffProfile.builder()
                .tenantId(tenantId)
                .code(request.getCode())
                .name(request.getName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .designation(request.getDesignation())
                .branchId(request.getBranchId())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .joiningDate(LocalDate.now())
                .status("ACTIVE")
                .roles(roles)
                .build();

        StaffProfile saved = staffRepository.save(staff);

        auditService.record(tenantId, null, "STAFF", "STAFF_CREATED",
                "StaffProfile", saved.getId().toString(), null, "{\"code\":\"" + saved.getCode() + "\"}", null);

        String branchName = saved.getBranchId() != null
                ? branchRepository.findById(saved.getBranchId()).map(Branch::getName).orElse(null)
                : null;

        return toDto(saved, branchName);
    }

    @Transactional
    public StaffDto updateStaff(UUID staffId, UpdateStaffRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        StaffProfile staff = staffRepository.findById(staffId)
                .filter(s -> tenantId == null || s.getTenantId().equals(tenantId))
                .orElseThrow(() -> new IllegalArgumentException("Staff member not found"));

        if (request.getName() != null) staff.setName(request.getName());
        if (request.getPhone() != null) staff.setPhone(request.getPhone());
        if (request.getEmail() != null) staff.setEmail(request.getEmail());
        if (request.getDesignation() != null) staff.setDesignation(request.getDesignation());
        if (request.getBranchId() != null) staff.setBranchId(request.getBranchId());
        if (request.getStatus() != null) staff.setStatus(request.getStatus());

        if (request.getRoles() != null) {
            Set<Role> roles = new HashSet<>();
            for (String rName : request.getRoles()) {
                roleRepository.findByTenantIdAndName(tenantId, rName).ifPresent(roles::add);
            }
            staff.setRoles(roles);
        }

        StaffProfile updated = staffRepository.save(staff);
        auditService.record(tenantId, null, "STAFF", "STAFF_UPDATED",
                "StaffProfile", updated.getId().toString(), null, "{\"code\":\"" + updated.getCode() + "\"}", null);

        String branchName = updated.getBranchId() != null
                ? branchRepository.findById(updated.getBranchId()).map(Branch::getName).orElse(null)
                : null;

        return toDto(updated, branchName);
    }

    private StaffDto toDto(StaffProfile staff, String branchName) {
        return StaffDto.builder()
                .id(staff.getId())
                .tenantId(staff.getTenantId())
                .branchId(staff.getBranchId())
                .branchName(branchName)
                .code(staff.getCode())
                .name(staff.getName())
                .phone(staff.getPhone())
                .email(staff.getEmail())
                .designation(staff.getDesignation())
                .photoUrl(staff.getPhotoUrl())
                .joiningDate(staff.getJoiningDate())
                .status(staff.getStatus())
                .roles(staff.getRoles().stream().map(Role::getName).toList())
                .build();
    }
}

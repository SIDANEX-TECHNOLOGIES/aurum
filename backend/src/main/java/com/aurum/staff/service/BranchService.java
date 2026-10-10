package com.aurum.staff.service;

import com.aurum.common.context.TenantContext;
import com.aurum.staff.api.StaffDtos.*;
import com.aurum.staff.domain.Branch;
import com.aurum.staff.repo.BranchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BranchService {

    private final BranchRepository branchRepository;

    @Transactional(readOnly = true)
    public List<BranchDto> listBranches() {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) return List.of();

        return branchRepository.findByTenantId(tenantId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public BranchDto createBranch(CreateBranchRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new IllegalStateException("Tenant context not set");
        }

        if (branchRepository.findByTenantIdAndCode(tenantId, request.getCode()).isPresent()) {
            throw new IllegalArgumentException("Branch code '" + request.getCode() + "' already exists");
        }

        Branch branch = Branch.builder()
                .tenantId(tenantId)
                .code(request.getCode())
                .name(request.getName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .address(request.getAddress())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .isHeadOffice(request.isHeadOffice())
                .status("ACTIVE")
                .build();

        return toDto(branchRepository.save(branch));
    }

    private BranchDto toDto(Branch b) {
        return BranchDto.builder()
                .id(b.getId())
                .tenantId(b.getTenantId())
                .code(b.getCode())
                .name(b.getName())
                .phone(b.getPhone())
                .email(b.getEmail())
                .address(b.getAddress())
                .city(b.getCity())
                .state(b.getState())
                .pincode(b.getPincode())
                .isHeadOffice(b.isHeadOffice())
                .status(b.getStatus())
                .build();
    }
}

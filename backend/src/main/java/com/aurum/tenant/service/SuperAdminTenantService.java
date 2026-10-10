package com.aurum.tenant.service;

import com.aurum.staff.domain.Branch;
import com.aurum.staff.domain.Role;
import com.aurum.staff.domain.RolePermission;
import com.aurum.staff.domain.StaffProfile;
import com.aurum.staff.repo.BranchRepository;
import com.aurum.staff.repo.RolePermissionRepository;
import com.aurum.staff.repo.RoleRepository;
import com.aurum.staff.repo.StaffProfileRepository;
import com.aurum.tenant.api.SuperAdminDtos.*;
import com.aurum.tenant.api.TenantConfigDto;
import com.aurum.tenant.domain.FeatureKey;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.domain.TenantBranding;
import com.aurum.tenant.repo.TenantBrandingRepository;
import com.aurum.tenant.repo.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SuperAdminTenantService {

    private final TenantRepository tenantRepository;
    private final TenantBrandingRepository brandingRepository;
    private final FeatureService featureService;
    private final BranchRepository branchRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final StaffProfileRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantService tenantService;

    @Transactional
    public TenantConfigDto createTenantWithDefaults(CreateTenantPlatformRequest request) {
        if (tenantRepository.existsByCode(request.getCode())) {
            throw new IllegalArgumentException("Tenant code '" + request.getCode() + "' already exists");
        }

        // 1. Create Tenant
        Tenant tenant = Tenant.builder()
                .code(request.getCode())
                .name(request.getName())
                .status("ACTIVE")
                .build();
        Tenant savedTenant = tenantRepository.save(tenant);
        UUID tenantId = savedTenant.getId();

        // 2. Create Branding
        TenantBranding branding = TenantBranding.builder()
                .tenantId(tenantId)
                .displayName(request.getName())
                .primaryColor(request.getPrimaryColor() != null ? request.getPrimaryColor() : "#D4AF37")
                .secondaryColor(request.getAccentColor() != null ? request.getAccentColor() : "#B8860B")
                .accentColor("#F5ECC8")
                .fontFamily("Outfit")
                .logoUrl(request.getLogoUrl())
                .supportPhone(request.getSupportPhone() != null ? request.getSupportPhone() : "+91 98765 43210")
                .supportEmail(request.getSupportEmail() != null ? request.getSupportEmail() : "support@aurum.dev")
                .currency("INR")
                .timezone("Asia/Kolkata")
                .defaultLanguage("en")
                .build();
        brandingRepository.save(branding);

        // 3. Initialize Features
        for (FeatureKey key : FeatureKey.values()) {
            Long limit = (key == FeatureKey.PRODUCT_LIMIT) ? 200L : null;
            featureService.setFeature(tenantId, key, true, limit);
        }

        // 4. Create Head Office Branch
        Branch headOffice = Branch.builder()
                .tenantId(tenantId)
                .code("HO-01")
                .name(request.getName() + " - Main Branch")
                .isHeadOffice(true)
                .status("ACTIVE")
                .build();
        Branch savedBranch = branchRepository.save(headOffice);

        // 5. Seed Roles & Owner
        Role ownerRole = Role.builder()
                .tenantId(tenantId)
                .name("OWNER")
                .description("Platform Owner")
                .isSystem(true)
                .build();
        Role savedOwnerRole = roleRepository.save(ownerRole);

        // Seed OWNER permissions
        List<String> defaultPerms = List.of(
                "tenant.read", "tenant.update", "tenant.features",
                "staff.read", "staff.create", "staff.update", "staff.delete",
                "branch.read", "branch.create", "branch.update",
                "customer.read", "customer.create", "customer.update", "customer.kyc",
                "scheme.read", "scheme.create", "scheme.update", "scheme.enrol", "scheme.close",
                "payment.read", "payment.create", "payment.refund",
                "rates.read", "rates.update", "digigold.read", "catalog.read",
                "order.read", "inventory.read", "invoice.read", "invoice.create",
                "accounts.read", "reports.read", "audit.read"
        );
        for (String p : defaultPerms) {
            rolePermissionRepository.save(RolePermission.builder()
                    .tenantId(tenantId)
                    .role(savedOwnerRole)
                    .permission(p)
                    .build());
        }

        // Create initial OWNER staff profile
        StaffProfile ownerStaff = StaffProfile.builder()
                .tenantId(tenantId)
                .branchId(savedBranch.getId())
                .code("OWNER001")
                .name(request.getOwnerName())
                .phone(request.getOwnerPhone())
                .email(request.getOwnerEmail())
                .designation("Owner / Partner")
                .passwordHash(passwordEncoder.encode(request.getOwnerPassword()))
                .joiningDate(LocalDate.now())
                .status("ACTIVE")
                .roles(Set.of(savedOwnerRole))
                .build();
        staffRepository.save(ownerStaff);

        return tenantService.getTenantConfigById(tenantId).orElseThrow();
    }

    @Transactional
    public TenantConfigDto updateBranding(UUID tenantId, UpdateBrandingRequest request) {
        TenantBranding branding = brandingRepository.findByTenantId(tenantId)
                .orElseGet(() -> TenantBranding.builder().tenantId(tenantId).displayName("Jewellers").build());

        if (request.getDisplayName() != null) branding.setDisplayName(request.getDisplayName());
        if (request.getLogoUrl() != null) branding.setLogoUrl(request.getLogoUrl());
        if (request.getIconUrl() != null) branding.setIconUrl(request.getIconUrl());
        if (request.getSplashUrl() != null) branding.setSplashUrl(request.getSplashUrl());
        if (request.getPrimaryColor() != null) branding.setPrimaryColor(request.getPrimaryColor());
        if (request.getSecondaryColor() != null) branding.setSecondaryColor(request.getSecondaryColor());
        if (request.getAccentColor() != null) branding.setAccentColor(request.getAccentColor());
        if (request.getFontFamily() != null) branding.setFontFamily(request.getFontFamily());
        if (request.getSupportPhone() != null) branding.setSupportPhone(request.getSupportPhone());
        if (request.getSupportEmail() != null) branding.setSupportEmail(request.getSupportEmail());
        if (request.getWhatsappNumber() != null) branding.setWhatsappNumber(request.getWhatsappNumber());

        brandingRepository.save(branding);
        return tenantService.getTenantConfigById(tenantId).orElseThrow();
    }

    @Transactional
    public void toggleFeature(UUID tenantId, ToggleFeatureRequest request) {
        featureService.setFeature(tenantId, request.getFeatureKey(), request.isEnabled(), request.getLimitValue());
    }
}

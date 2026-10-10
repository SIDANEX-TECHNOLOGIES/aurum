package com.aurum.tenant.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.tenant.api.SuperAdminDtos.*;
import com.aurum.tenant.service.SuperAdminTenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/super-admin/tenants")
@RequiredArgsConstructor
@Tag(name = "Super Admin Platform", description = "Platform owner APIs to create tenants, toggle features, and update branding")
public class SuperAdminTenantController {

    private final SuperAdminTenantService superAdminTenantService;

    @PostMapping
    @Operation(summary = "Onboard a new jewellery store tenant with default roles, head office, and first OWNER account")
    public ResponseEntity<ApiResponse<TenantConfigDto>> createTenant(
            @Valid @RequestBody CreateTenantPlatformRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Tenant onboarded successfully", superAdminTenantService.createTenantWithDefaults(request)));
    }

    @PutMapping("/{tenantId}/branding")
    @Operation(summary = "Update store branding (colors, logo, fonts, contact)")
    public ResponseEntity<ApiResponse<TenantConfigDto>> updateBranding(
            @PathVariable UUID tenantId,
            @Valid @RequestBody UpdateBrandingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Branding updated", superAdminTenantService.updateBranding(tenantId, request)));
    }

    @PutMapping("/{tenantId}/features")
    @Operation(summary = "Toggle a feature flag for a tenant")
    public ResponseEntity<ApiResponse<String>> toggleFeature(
            @PathVariable UUID tenantId,
            @Valid @RequestBody ToggleFeatureRequest request) {
        superAdminTenantService.toggleFeature(tenantId, request);
        return ResponseEntity.ok(ApiResponse.ok("Feature updated"));
    }
}

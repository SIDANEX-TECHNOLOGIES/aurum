package com.aurum.tenant.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.tenant.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public/tenants")
@RequiredArgsConstructor
@Tag(name = "Tenant", description = "Public tenant directory and configuration")
public class TenantController {

    private final TenantService tenantService;

    @GetMapping
    @Operation(summary = "List all active tenants")
    public ResponseEntity<ApiResponse<List<TenantDto>>> getTenants() {
        return ResponseEntity.ok(ApiResponse.ok(tenantService.findAllTenants()));
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get tenant details by tenant code")
    public ResponseEntity<ApiResponse<TenantDto>> getTenantByCode(@PathVariable String code) {
        return tenantService.findByCode(code)
                .map(t -> ResponseEntity.ok(ApiResponse.ok(t)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}

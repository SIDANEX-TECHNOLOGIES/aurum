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

    @GetMapping("/config")
    @Operation(summary = "Get current tenant configuration resolved by X-Tenant-Code header or Host domain")
    public ResponseEntity<ApiResponse<TenantConfigDto>> getTenantConfig(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @RequestHeader(value = "Host", required = false) String host) {
        if (tenantCode != null && !tenantCode.isBlank()) {
            return tenantService.getTenantConfigByCode(tenantCode)
                    .map(c -> ResponseEntity.ok(ApiResponse.ok(c)))
                    .orElseGet(() -> ResponseEntity.notFound().build());
        }
        if (host != null && !host.isBlank()) {
            String domain = host.split(":")[0];
            var byDomain = tenantService.getTenantConfigByDomain(domain);
            if (byDomain.isPresent()) {
                return ResponseEntity.ok(ApiResponse.ok(byDomain.get()));
            }
        }
        // Default to demo-jewellers if none matched in dev
        return tenantService.getTenantConfigByCode("demo-jewellers")
                .map(c -> ResponseEntity.ok(ApiResponse.ok(c)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/config/{code}")
    @Operation(summary = "Get tenant configuration by tenant code")
    public ResponseEntity<ApiResponse<TenantConfigDto>> getTenantConfigByCodeParam(@PathVariable String code) {
        return tenantService.getTenantConfigByCode(code)
                .map(c -> ResponseEntity.ok(ApiResponse.ok(c)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get tenant details by tenant code")
    public ResponseEntity<ApiResponse<TenantDto>> getTenantByCode(@PathVariable String code) {
        return tenantService.findByCode(code)
                .map(t -> ResponseEntity.ok(ApiResponse.ok(t)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}

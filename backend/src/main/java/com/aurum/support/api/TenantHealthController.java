package com.aurum.support.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.support.api.SupportDtos.TenantHealthDto;
import com.aurum.support.service.TenantHealthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/super-admin/tenants")
@RequiredArgsConstructor
public class TenantHealthController {

    private final TenantHealthService healthService;

    @GetMapping("/health")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('OWNER')")
    public ResponseEntity<ApiResponse<List<TenantHealthDto>>> getPlatformTenantsHealth() {
        return ResponseEntity.ok(ApiResponse.ok(healthService.getPlatformTenantsHealth()));
    }
}

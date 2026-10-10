package com.aurum.insights.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.context.TenantContext;
import com.aurum.insights.api.AnalyticsDtos.*;
import com.aurum.insights.service.ExecutiveAnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final ExecutiveAnalyticsService analyticsService;

    @GetMapping("/dashboard/kpis")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ExecutiveDashboardKpis>> getDashboardKpis() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardKpis(tenantId)));
    }

    @GetMapping("/dashboard/trends")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ExecutiveDashboardTrends>> getDashboardTrends() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardTrends(tenantId)));
    }

    @GetMapping("/dashboard/forecast")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ForecastDto>> getDashboardForecast() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getForecast(tenantId)));
    }

    @GetMapping("/dashboard/insights")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<AiInsightDto>>> getAiInsights() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getAiInsights(tenantId)));
    }

    @GetMapping("/customer-dashboard")
    public ResponseEntity<ApiResponse<CustomerDashboardDto>> getCustomerDashboard(
            @RequestParam(required = false) UUID customerId
    ) {
        UUID tenantId = TenantContext.getTenantId();
        UUID cid = customerId != null ? customerId : UUID.fromString("c0000000-0000-0000-0000-000000000001");
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getCustomerDashboard(tenantId, cid)));
    }
}

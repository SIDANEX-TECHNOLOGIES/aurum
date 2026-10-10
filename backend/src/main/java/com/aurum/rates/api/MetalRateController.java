package com.aurum.rates.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.context.TenantContext;
import com.aurum.rates.service.MetalRateService;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Metal Rates & Alerts", description = "Live bullion prices, price charts, SSE tickers, and rate alerts")
public class MetalRateController {

    private final MetalRateService metalRateService;
    private final TenantRepository tenantRepository;

    @GetMapping("/public/rates/latest")
    @Operation(summary = "Get current rates for tenant (Public)")
    public ResponseEntity<ApiResponse<List<RateDtos.RateResponse>>> getLatestRates(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode
    ) {
        UUID tenantId = resolveTenantId(tenantCode);
        List<RateDtos.RateResponse> rates = metalRateService.getCurrentRates(tenantId);
        return ResponseEntity.ok(ApiResponse.ok(rates));
    }

    @GetMapping("/public/rates/history")
    @Operation(summary = "Get historical rates for time-series charts (Public)")
    public ResponseEntity<ApiResponse<RateDtos.RateHistoryResponse>> getRateHistory(
            @RequestParam(defaultValue = "GOLD") String metal,
            @RequestParam(defaultValue = "22K") String purity,
            @RequestParam(defaultValue = "1W") String period,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode
    ) {
        UUID tenantId = resolveTenantId(tenantCode);
        RateDtos.RateHistoryResponse history = metalRateService.getRateHistory(tenantId, metal, purity, period);
        return ResponseEntity.ok(ApiResponse.ok(history));
    }

    @GetMapping(value = "/rates/live/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to live rate updates via Server-Sent Events (SSE)")
    public SseEmitter subscribeToLiveRates(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode
    ) {
        UUID tenantId = resolveTenantId(tenantCode);
        return metalRateService.subscribeLiveRates(tenantId);
    }

    @PostMapping("/rates")
    @Operation(summary = "Update current metal rates (Staff only)")
    public ResponseEntity<ApiResponse<List<RateDtos.RateResponse>>> updateRates(
            @Valid @RequestBody RateDtos.BatchUpdateRatesRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        String username = auth != null ? auth.getName() : "staff";
        List<RateDtos.RateResponse> updated = metalRateService.updateRates(tenantId, request, username);
        return ResponseEntity.ok(ApiResponse.ok("Metal rates updated successfully", updated));
    }

    @PostMapping("/rates/undo")
    @Operation(summary = "Undo last rate update entry with audit rollback")
    public ResponseEntity<ApiResponse<Void>> undoLastRate(Authentication auth) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        String username = auth != null ? auth.getName() : "staff";
        metalRateService.undoLastRateUpdate(tenantId, username);
        return ResponseEntity.ok(ApiResponse.ok("Last rate change successfully reverted", null));
    }

    @PostMapping("/rates/alerts")
    @Operation(summary = "Create price alert (Customer)")
    public ResponseEntity<ApiResponse<RateDtos.RateAlertResponse>> createAlert(
            @Valid @RequestBody RateDtos.CreateRateAlertRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        RateDtos.RateAlertResponse alert = metalRateService.createAlert(tenantId, customerId, request);
        return ResponseEntity.ok(ApiResponse.ok("Rate alert scheduled", alert));
    }

    @GetMapping("/rates/alerts")
    @Operation(summary = "Get active price alerts for customer")
    public ResponseEntity<ApiResponse<List<RateDtos.RateAlertResponse>>> getCustomerAlerts(Authentication auth) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        List<RateDtos.RateAlertResponse> alerts = metalRateService.getCustomerAlerts(tenantId, customerId);
        return ResponseEntity.ok(ApiResponse.ok(alerts));
    }

    @DeleteMapping("/rates/alerts/{id}")
    @Operation(summary = "Cancel price alert")
    public ResponseEntity<ApiResponse<Void>> cancelAlert(
            @PathVariable UUID id,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        metalRateService.cancelAlert(tenantId, id, customerId);
        return ResponseEntity.ok(ApiResponse.ok("Rate alert cancelled", null));
    }

    private UUID resolveTenantId(String tenantCode) {
        if (TenantContext.getTenantId() != null) {
            return TenantContext.getTenantId();
        }
        if (tenantCode != null && !tenantCode.isBlank()) {
            return tenantRepository.findByCode(tenantCode)
                    .map(Tenant::getId)
                    .orElseThrow(() -> new IllegalArgumentException("Tenant not found for code: " + tenantCode));
        }
        return tenantRepository.findByCode("demo-jewellers")
                .map(Tenant::getId)
                .orElseThrow(() -> new IllegalStateException("Default tenant not configured"));
    }
}

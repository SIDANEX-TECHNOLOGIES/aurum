package com.aurum.agent.api;

import com.aurum.agent.domain.AgentProfile;
import com.aurum.agent.service.AgentCollectionService;
import com.aurum.common.api.ApiResponse;
import com.aurum.common.context.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/agent")
@RequiredArgsConstructor
@Tag(name = "Agent Collections & Field Settlements", description = "Door-to-door chit instalments, mobile digi gold collection, offline sync and cashier handover")
public class AgentCollectionController {

    private final AgentCollectionService agentService;

    @GetMapping("/today")
    @Operation(summary = "Get today's assigned collection route and due customers")
    public ResponseEntity<ApiResponse<List<AgentDtos.DueCustomerItem>>> getTodayRoute(Authentication auth) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID staffId = resolveStaffId(auth);
        AgentProfile agent = agentService.getOrCreateAgentProfile(tenantId, staffId);
        List<AgentDtos.DueCustomerItem> dues = agentService.getTodayRoute(tenantId, agent.getId());
        return ResponseEntity.ok(ApiResponse.ok(dues));
    }

    @PostMapping("/collections")
    @Operation(summary = "Sync batch collections from offline SQLite queue with idempotency keys")
    public ResponseEntity<ApiResponse<AgentDtos.BatchCollectionSyncResponse>> syncCollections(
            @Valid @RequestBody AgentDtos.BatchCollectionSyncRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID staffId = resolveStaffId(auth);
        AgentProfile agent = agentService.getOrCreateAgentProfile(tenantId, staffId);
        AgentDtos.BatchCollectionSyncResponse response = agentService.syncCollections(tenantId, agent.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Collections synced successfully", response));
    }

    @PostMapping("/visits")
    @Operation(summary = "Record customer door visit status and promise-to-pay date")
    public ResponseEntity<ApiResponse<Void>> recordVisit(
            @Valid @RequestBody AgentDtos.RecordVisitRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID staffId = resolveStaffId(auth);
        AgentProfile agent = agentService.getOrCreateAgentProfile(tenantId, staffId);
        agentService.recordVisit(tenantId, agent.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Visit logged successfully", null));
    }

    @GetMapping("/summary/today")
    @Operation(summary = "Get daily collection summary, totals by payment mode and cash-in-hand")
    public ResponseEntity<ApiResponse<AgentDtos.AgentDailySummaryResponse>> getDailySummary(Authentication auth) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID staffId = resolveStaffId(auth);
        AgentProfile agent = agentService.getOrCreateAgentProfile(tenantId, staffId);
        AgentDtos.AgentDailySummaryResponse summary = agentService.getDailySummary(tenantId, agent.getId());
        return ResponseEntity.ok(ApiResponse.ok(summary));
    }

    @PostMapping("/handover")
    @Operation(summary = "Submit end-of-day cash collection handover for cashier settlement")
    public ResponseEntity<ApiResponse<AgentDtos.HandoverDetailsResponse>> submitHandover(
            @Valid @RequestBody AgentDtos.SubmitHandoverRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID staffId = resolveStaffId(auth);
        AgentProfile agent = agentService.getOrCreateAgentProfile(tenantId, staffId);
        AgentDtos.HandoverDetailsResponse handover = agentService.submitHandover(tenantId, agent.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Handover submitted for cashier review", handover));
    }

    // --- Admin & Cashier Settlement Endpoints ---

    @GetMapping("/admin/handovers")
    @Operation(summary = "List field agent handovers for cashier settlement (Staff only)")
    public ResponseEntity<ApiResponse<Page<AgentDtos.HandoverDetailsResponse>>> getHandovers(
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        Page<AgentDtos.HandoverDetailsResponse> handovers = agentService.getHandovers(tenantId, status, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.ok(handovers));
    }

    @PostMapping("/admin/handovers/{id}/review")
    @Operation(summary = "Approve or dispute agent cash handover (Cashier only)")
    public ResponseEntity<ApiResponse<AgentDtos.HandoverDetailsResponse>> reviewHandover(
            @PathVariable UUID id,
            @Valid @RequestBody AgentDtos.ReviewHandoverRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID cashierId = resolveStaffId(auth);
        AgentDtos.HandoverDetailsResponse handover = agentService.reviewHandover(tenantId, id, request, cashierId);
        return ResponseEntity.ok(ApiResponse.ok("Handover status updated", handover));
    }

    private UUID resolveStaffId(Authentication auth) {
        if (auth != null && auth.getName() != null && auth.getName().length() == 36) {
            try {
                return UUID.fromString(auth.getName());
            } catch (Exception ignored) {}
        }
        return UUID.randomUUID();
    }
}

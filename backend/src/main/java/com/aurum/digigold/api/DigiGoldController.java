package com.aurum.digigold.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.context.TenantContext;
import com.aurum.digigold.domain.WalletLedger;
import com.aurum.digigold.service.DigiGoldService;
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
@RequestMapping("/api/v1/digigold")
@RequiredArgsConstructor
@Tag(name = "Digi Gold & Silver", description = "Digital bullion accumulation, live quotes, vault wallet, SIP and sell payouts")
public class DigiGoldController {

    private final DigiGoldService digiGoldService;

    @PostMapping("/quotes")
    @Operation(summary = "Get live locked 2-minute quote for Digi Gold / Silver (Buy or Sell)")
    public ResponseEntity<ApiResponse<DigiGoldDtos.DigiQuoteResponse>> getQuote(
            @Valid @RequestBody DigiGoldDtos.DigiQuoteRequest request
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        DigiGoldDtos.DigiQuoteResponse quote = digiGoldService.getQuote(tenantId, request);
        return ResponseEntity.ok(ApiResponse.ok(quote));
    }

    @GetMapping("/wallet")
    @Operation(summary = "Get customer metal wallet holdings, valuation & PnL")
    public ResponseEntity<ApiResponse<DigiGoldDtos.WalletHoldingsResponse>> getWallet(Authentication auth) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        DigiGoldDtos.WalletHoldingsResponse holdings = digiGoldService.getHoldings(tenantId, customerId);
        return ResponseEntity.ok(ApiResponse.ok(holdings));
    }

    @PostMapping("/wallet/disclaimer")
    @Operation(summary = "Accept regulatory disclaimer for digital bullion trading")
    public ResponseEntity<ApiResponse<Void>> acceptDisclaimer(
            @Valid @RequestBody DigiGoldDtos.AcceptDisclaimerRequest req,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        if (Boolean.TRUE.equals(req.getAccepted())) {
            digiGoldService.acceptDisclaimer(tenantId, customerId);
        }
        return ResponseEntity.ok(ApiResponse.ok("Disclaimer accepted", null));
    }

    @PostMapping("/buy")
    @Operation(summary = "Execute digital metal buy using locked quote")
    public ResponseEntity<ApiResponse<DigiGoldDtos.WalletHoldingsResponse>> buyMetal(
            @Valid @RequestBody DigiGoldDtos.BuyDigiMetalRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        DigiGoldDtos.WalletHoldingsResponse holdings = digiGoldService.buyMetal(tenantId, customerId, request);
        return ResponseEntity.ok(ApiResponse.ok("Digital bullion credited successfully to vault", holdings));
    }

    @PostMapping("/sell")
    @Operation(summary = "Sell digital metal from vault for cash/UPI payout")
    public ResponseEntity<ApiResponse<DigiGoldDtos.SellPayoutResponse>> sellMetal(
            @Valid @RequestBody DigiGoldDtos.SellDigiMetalRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        DigiGoldDtos.SellPayoutResponse payout = digiGoldService.sellMetal(tenantId, customerId, request);
        return ResponseEntity.ok(ApiResponse.ok("Sell order submitted for bank payout", payout));
    }

    @GetMapping("/ledger")
    @Operation(summary = "Get customer's append-only digital metal ledger transactions")
    public ResponseEntity<ApiResponse<Page<WalletLedger>>> getLedger(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        Page<WalletLedger> entries = digiGoldService.getLedgerEntries(tenantId, customerId, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.ok(entries));
    }

    // --- SIP (Recurring Accumulator) ---

    @PostMapping("/sips")
    @Operation(summary = "Create recurring Gold SIP accumulator")
    public ResponseEntity<ApiResponse<DigiGoldDtos.SipResponse>> createSip(
            @Valid @RequestBody DigiGoldDtos.CreateSipRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        DigiGoldDtos.SipResponse sip = digiGoldService.createSip(tenantId, customerId, request);
        return ResponseEntity.ok(ApiResponse.ok("Gold SIP started successfully", sip));
    }

    @GetMapping("/sips")
    @Operation(summary = "Get customer's active and past Gold SIPs")
    public ResponseEntity<ApiResponse<List<DigiGoldDtos.SipResponse>>> getSips(Authentication auth) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        List<DigiGoldDtos.SipResponse> sips = digiGoldService.getCustomerSips(tenantId, customerId);
        return ResponseEntity.ok(ApiResponse.ok(sips));
    }

    @PatchMapping("/sips/{id}/status")
    @Operation(summary = "Pause, resume or cancel Gold SIP")
    public ResponseEntity<ApiResponse<DigiGoldDtos.SipResponse>> updateSipStatus(
            @PathVariable UUID id,
            @RequestParam String status,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID customerId = UUID.fromString(auth.getName());
        DigiGoldDtos.SipResponse sip = digiGoldService.updateSipStatus(tenantId, id, customerId, status);
        return ResponseEntity.ok(ApiResponse.ok("SIP status updated", sip));
    }

    // --- Admin Payout Reviews ---

    @GetMapping("/admin/payouts")
    @Operation(summary = "Get sell payout requests queue (Staff only)")
    public ResponseEntity<ApiResponse<Page<DigiGoldDtos.SellPayoutResponse>>> getPayoutsQueue(
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        Page<DigiGoldDtos.SellPayoutResponse> payouts = digiGoldService.getPayouts(tenantId, status, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.ok(payouts));
    }

    @PostMapping("/admin/payouts/{id}/review")
    @Operation(summary = "Review, approve or reject sell payout request (Staff only)")
    public ResponseEntity<ApiResponse<DigiGoldDtos.SellPayoutResponse>> reviewPayout(
            @PathVariable UUID id,
            @Valid @RequestBody DigiGoldDtos.ReviewPayoutRequest request,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID staffId = auth != null && auth.getName() != null && auth.getName().length() == 36
                ? UUID.fromString(auth.getName()) : null;
        DigiGoldDtos.SellPayoutResponse payout = digiGoldService.reviewPayout(tenantId, id, request, staffId);
        return ResponseEntity.ok(ApiResponse.ok("Payout review processed", payout));
    }
}

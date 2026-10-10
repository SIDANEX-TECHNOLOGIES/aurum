package com.aurum.loyalty.api;

import com.aurum.common.context.TenantContext;
import com.aurum.loyalty.api.LoyaltyDtos.*;
import com.aurum.loyalty.service.LoyaltyService;
import com.aurum.loyalty.service.ReferralService;
import com.aurum.loyalty.service.ScratchCardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/loyalty")
@RequiredArgsConstructor
public class LoyaltyController {

    private final LoyaltyService loyaltyService;
    private final ReferralService referralService;
    private final ScratchCardService scratchCardService;

    // --- Loyalty Tiers ---
    @GetMapping("/tiers")
    public ResponseEntity<List<LoyaltyTierDto>> getTiers() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.getAllTiers(tenantId));
    }

    @PostMapping("/tiers")
    public ResponseEntity<LoyaltyTierDto> createOrUpdateTier(@Valid @RequestBody CreateTierRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.createOrUpdateTier(tenantId, request));
    }

    // --- Customer Loyalty Account & Ledger ---
    @GetMapping("/accounts/{customerId}")
    public ResponseEntity<CustomerLoyaltyAccountDto> getCustomerAccount(@PathVariable UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.getAccountSummary(tenantId, customerId));
    }

    @GetMapping("/accounts/{customerId}/ledger")
    public ResponseEntity<Page<PointsLedgerEntryDto>> getCustomerLedger(
            @PathVariable UUID customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.getCustomerLedger(tenantId, customerId, PageRequest.of(page, size)));
    }

    @PostMapping("/points/adjust")
    public ResponseEntity<PointsLedgerEntryDto> adjustPoints(@Valid @RequestBody AdjustPointsRequest req) {
        UUID tenantId = TenantContext.getTenantId();
        var entry = loyaltyService.awardPoints(
                tenantId,
                req.getCustomerId(),
                req.getPoints(),
                "ADJUSTMENT",
                "MANUAL_ADJUSTMENT",
                UUID.randomUUID().toString(),
                req.getDescription(),
                null,
                null
        );
        return ResponseEntity.ok(loyaltyService.toLedgerDto(entry));
    }

    // --- Reward Catalog & Redemption ---
    @GetMapping("/catalog")
    public ResponseEntity<List<RewardCatalogItemDto>> getRewardCatalog() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.getCatalog(tenantId));
    }

    @PostMapping("/catalog")
    public ResponseEntity<RewardCatalogItemDto> createCatalogItem(@Valid @RequestBody CreateRewardItemRequest req) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.createRewardCatalogItem(tenantId, req));
    }

    @PostMapping("/rewards/redeem")
    public ResponseEntity<CustomerRewardVoucherDto> redeemReward(
            @RequestParam UUID customerId,
            @Valid @RequestBody RedeemRewardRequest req
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.redeemReward(tenantId, customerId, req.getRewardCatalogId()));
    }

    @GetMapping("/vouchers/{customerId}")
    public ResponseEntity<List<CustomerRewardVoucherDto>> getCustomerVouchers(@PathVariable UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.getCustomerVouchers(tenantId, customerId));
    }

    @PostMapping("/vouchers/consume")
    public ResponseEntity<CustomerRewardVoucherDto> consumeVoucher(@Valid @RequestBody ConsumeVoucherRequest req) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(loyaltyService.consumeVoucher(tenantId, req.getVoucherCode(), req.getBillReference()));
    }

    // --- Referrals ---
    @GetMapping("/referrals/{customerId}")
    public ResponseEntity<CustomerReferralSummaryDto> getReferralSummary(@PathVariable UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(referralService.getReferralSummary(tenantId, customerId));
    }

    @PostMapping("/referrals/qualify/{refereeCustomerId}")
    public ResponseEntity<Boolean> qualifyReferral(@PathVariable UUID refereeCustomerId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(referralService.qualifyReferral(tenantId, refereeCustomerId));
    }

    // --- Gamified Scratch Cards ---
    @GetMapping("/scratch-cards/{customerId}")
    public ResponseEntity<List<ScratchCardDto>> getScratchCards(@PathVariable UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(scratchCardService.getCustomerScratchCards(tenantId, customerId));
    }

    @PostMapping("/scratch-cards/{cardId}/scratch")
    public ResponseEntity<ScratchCardResultDto> scratchCard(
            @PathVariable UUID cardId,
            @RequestParam UUID customerId
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(scratchCardService.scratchCard(tenantId, customerId, cardId));
    }
}

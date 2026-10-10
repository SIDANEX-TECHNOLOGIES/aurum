package com.aurum.loyalty.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.loyalty.api.LoyaltyDtos.*;
import com.aurum.loyalty.domain.*;
import com.aurum.loyalty.repo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoyaltyService {

    private final LoyaltyTierRepository tierRepository;
    private final CustomerLoyaltyAccountRepository accountRepository;
    private final PointsLedgerRepository pointsLedgerRepository;
    private final RewardCatalogRepository rewardCatalogRepository;
    private final CustomerRewardVoucherRepository voucherRepository;
    private final ScratchCardRepository scratchCardRepository;
    private final CustomerRepository customerRepository;

    private final SecureRandom random = new SecureRandom();

    /**
     * Retrieves or initializes a customer's loyalty account and computes current tier.
     */
    @Transactional
    public CustomerLoyaltyAccount getOrCreateAccount(UUID tenantId, UUID customerId) {
        return accountRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .orElseGet(() -> {
                    List<LoyaltyTier> tiers = tierRepository.findByTenantIdOrderByDisplayOrderAsc(tenantId);
                    LoyaltyTier defaultTier = tiers.isEmpty() ? null : tiers.get(0);
                    CustomerLoyaltyAccount newAccount = CustomerLoyaltyAccount.builder()
                            .tenantId(tenantId)
                            .customerId(customerId)
                            .currentTier(defaultTier)
                            .totalPointsBalance(0L)
                            .lifetimePointsEarned(0L)
                            .lifetimePointsRedeemed(0L)
                            .build();
                    return accountRepository.save(newAccount);
                });
    }

    /**
     * Awards points to customer, taking tier multiplier into consideration,
     * appends to immutable points ledger, and updates tier if threshold is reached.
     */
    @Transactional
    public PointsLedger awardPoints(UUID tenantId, UUID customerId, long basePoints,
                                    String entryType, String sourceRefType, String sourceRefId,
                                    String description, OffsetDateTime expiresAt, UUID staffActorId) {
        if (basePoints <= 0) {
            throw new IllegalArgumentException("Points to award must be strictly positive");
        }

        CustomerLoyaltyAccount account = getOrCreateAccount(tenantId, customerId);

        // Apply tier multiplier if multiplier > 1.00
        long effectivePoints = basePoints;
        if (account.getCurrentTier() != null && account.getCurrentTier().getPointsMultiplier() != null) {
            BigDecimal multiplier = account.getCurrentTier().getPointsMultiplier();
            effectivePoints = BigDecimal.valueOf(basePoints)
                    .multiply(multiplier)
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValue();
        }

        long newBalance = account.getTotalPointsBalance() + effectivePoints;
        long newLifetimeEarned = account.getLifetimePointsEarned() + effectivePoints;

        account.setTotalPointsBalance(newBalance);
        account.setLifetimePointsEarned(newLifetimeEarned);

        // Check for Tier upgrade based on lifetime points earned
        List<LoyaltyTier> allTiers = tierRepository.findByTenantIdOrderByDisplayOrderAsc(tenantId);
        LoyaltyTier highestEligibleTier = account.getCurrentTier();
        for (LoyaltyTier tier : allTiers) {
            if (newLifetimeEarned >= tier.getMinPointsRequired()) {
                if (highestEligibleTier == null || tier.getMinPointsRequired() > highestEligibleTier.getMinPointsRequired()) {
                    highestEligibleTier = tier;
                }
            }
        }
        if (highestEligibleTier != null && !highestEligibleTier.equals(account.getCurrentTier())) {
            log.info("Customer {} upgraded from tier {} to tier {}", customerId,
                    account.getCurrentTier() != null ? account.getCurrentTier().getTierCode() : "NONE",
                    highestEligibleTier.getTierCode());
            account.setCurrentTier(highestEligibleTier);
        }

        accountRepository.save(account);

        // Append to points_ledger (append-only)
        PointsLedger ledgerEntry = PointsLedger.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .entryType(entryType != null ? entryType : "EARN")
                .points(effectivePoints)
                .balanceAfter(newBalance)
                .sourceReferenceType(sourceRefType)
                .sourceReferenceId(sourceRefId)
                .description(description)
                .expiresAt(expiresAt)
                .createdBy(staffActorId)
                .build();

        return pointsLedgerRepository.save(ledgerEntry);
    }

    /**
     * Deducts points from customer balance, appending to points ledger.
     */
    @Transactional
    public PointsLedger redeemPoints(UUID tenantId, UUID customerId, long pointsToDeduct,
                                     String sourceRefType, String sourceRefId, String description) {
        if (pointsToDeduct <= 0) {
            throw new IllegalArgumentException("Points to deduct must be strictly positive");
        }

        CustomerLoyaltyAccount account = getOrCreateAccount(tenantId, customerId);
        if (account.getTotalPointsBalance() < pointsToDeduct) {
            throw new IllegalStateException(String.format("Insufficient points balance: has %d, required %d",
                    account.getTotalPointsBalance(), pointsToDeduct));
        }

        long newBalance = account.getTotalPointsBalance() - pointsToDeduct;
        long newLifetimeRedeemed = account.getLifetimePointsRedeemed() + pointsToDeduct;

        account.setTotalPointsBalance(newBalance);
        account.setLifetimePointsRedeemed(newLifetimeRedeemed);
        accountRepository.save(account);

        // Append to points_ledger (negative points for debit)
        PointsLedger ledgerEntry = PointsLedger.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .entryType("REDEEM")
                .points(-pointsToDeduct)
                .balanceAfter(newBalance)
                .sourceReferenceType(sourceRefType)
                .sourceReferenceId(sourceRefId)
                .description(description)
                .build();

        return pointsLedgerRepository.save(ledgerEntry);
    }

    /**
     * Returns Customer Loyalty Account Summary including tier progression and unscratched cards count.
     */
    @Transactional(readOnly = true)
    public CustomerLoyaltyAccountDto getAccountSummary(UUID tenantId, UUID customerId) {
        CustomerLoyaltyAccount account = getOrCreateAccount(tenantId, customerId);
        Customer customer = customerRepository.findByTenantIdAndId(tenantId, customerId)
                .orElse(null);

        List<LoyaltyTier> tiers = tierRepository.findByTenantIdOrderByDisplayOrderAsc(tenantId);
        String nextTierName = null;
        Long pointsToNextTier = null;

        if (account.getCurrentTier() != null) {
            for (LoyaltyTier tier : tiers) {
                if (tier.getMinPointsRequired() > account.getCurrentTier().getMinPointsRequired()) {
                    nextTierName = tier.getTierName();
                    pointsToNextTier = Math.max(0, tier.getMinPointsRequired() - account.getLifetimePointsEarned());
                    break;
                }
            }
        } else if (!tiers.isEmpty()) {
            nextTierName = tiers.get(0).getTierName();
            pointsToNextTier = tiers.get(0).getMinPointsRequired();
        }

        long unscratched = scratchCardRepository.countByTenantIdAndCustomerIdAndIsScratchedFalse(tenantId, customerId);

        return CustomerLoyaltyAccountDto.builder()
                .customerId(customerId)
                .customerName(customer != null ? customer.getName() : "Customer")
                .customerCode(customer != null ? customer.getCustomerCode() : "")
                .currentTier(account.getCurrentTier() != null ? toTierDto(account.getCurrentTier()) : null)
                .totalPointsBalance(account.getTotalPointsBalance())
                .lifetimePointsEarned(account.getLifetimePointsEarned())
                .lifetimePointsRedeemed(account.getLifetimePointsRedeemed())
                .nextTierName(nextTierName)
                .pointsToNextTier(pointsToNextTier)
                .unscratchedCardsCount(unscratched)
                .build();
    }

    /**
     * Fetches points ledger statements for a customer.
     */
    @Transactional(readOnly = true)
    public Page<PointsLedgerEntryDto> getCustomerLedger(UUID tenantId, UUID customerId, Pageable pageable) {
        return pointsLedgerRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId, pageable)
                .map(this::toLedgerDto);
    }

    /**
     * Lists all tiers for a tenant.
     */
    @Transactional(readOnly = true)
    public List<LoyaltyTierDto> getAllTiers(UUID tenantId) {
        return tierRepository.findByTenantIdOrderByDisplayOrderAsc(tenantId).stream()
                .map(this::toTierDto)
                .toList();
    }

    /**
     * Creates or updates a tier.
     */
    @Transactional
    public LoyaltyTierDto createOrUpdateTier(UUID tenantId, CreateTierRequest request) {
        LoyaltyTier tier = tierRepository.findByTenantIdAndTierCode(tenantId, request.getTierCode())
                .orElseGet(() -> LoyaltyTier.builder()
                        .tenantId(tenantId)
                        .tierCode(request.getTierCode().toUpperCase().trim())
                        .build());

        tier.setTierName(request.getTierName());
        tier.setMinPointsRequired(request.getMinPointsRequired());
        tier.setPointsMultiplier(request.getPointsMultiplier());
        tier.setPerksDescription(request.getPerksDescription());
        if (request.getBadgeColor() != null) tier.setBadgeColor(request.getBadgeColor());
        if (request.getDisplayOrder() != null) tier.setDisplayOrder(request.getDisplayOrder());

        return toTierDto(tierRepository.save(tier));
    }

    /**
     * Lists active reward catalog items.
     */
    @Transactional(readOnly = true)
    public List<RewardCatalogItemDto> getCatalog(UUID tenantId) {
        return rewardCatalogRepository.findByTenantIdAndIsActiveTrueOrderByPointsCostAsc(tenantId).stream()
                .map(this::toCatalogDto)
                .toList();
    }

    /**
     * Creates a reward catalog item.
     */
    @Transactional
    public RewardCatalogItemDto createRewardCatalogItem(UUID tenantId, CreateRewardItemRequest req) {
        RewardCatalog item = RewardCatalog.builder()
                .tenantId(tenantId)
                .rewardCode(req.getRewardCode().toUpperCase().trim())
                .title(req.getTitle())
                .description(req.getDescription())
                .category(req.getCategory() != null ? req.getCategory() : "VOUCHER")
                .pointsCost(req.getPointsCost())
                .rewardValuePaise(req.getRewardValuePaise() != null ? req.getRewardValuePaise() : 0L)
                .minBillAmountPaise(req.getMinBillAmountPaise() != null ? req.getMinBillAmountPaise() : 0L)
                .validityDays(req.getValidityDays() != null ? req.getValidityDays() : 30)
                .stockQuantity(req.getStockQuantity() != null ? req.getStockQuantity() : -1)
                .isActive(true)
                .build();
        return toCatalogDto(rewardCatalogRepository.save(item));
    }

    /**
     * Customer redeems points for a reward catalog voucher.
     */
    @Transactional
    public CustomerRewardVoucherDto redeemReward(UUID tenantId, UUID customerId, UUID rewardCatalogId) {
        RewardCatalog catalogItem = rewardCatalogRepository.findByTenantIdAndId(tenantId, rewardCatalogId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Reward item not found"));

        if (!catalogItem.getIsActive()) {
            throw new IllegalStateException("Reward item is no longer active");
        }
        if (catalogItem.getStockQuantity() == 0) {
            throw new IllegalStateException("Reward item is out of stock");
        }

        // Deduct points
        redeemPoints(tenantId, customerId, catalogItem.getPointsCost(),
                "REWARD_REDEMPTION", catalogItem.getRewardCode(),
                "Redeemed reward: " + catalogItem.getTitle());

        // Decrement stock if finite
        if (catalogItem.getStockQuantity() > 0) {
            catalogItem.setStockQuantity(catalogItem.getStockQuantity() - 1);
            rewardCatalogRepository.save(catalogItem);
        }

        // Generate voucher
        String voucherCode = String.format("REW-%04d-%04d", random.nextInt(10000), random.nextInt(10000));
        CustomerRewardVoucher voucher = CustomerRewardVoucher.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .rewardCatalog(catalogItem)
                .voucherCode(voucherCode)
                .pointsSpent(catalogItem.getPointsCost())
                .discountAmountPaise(catalogItem.getRewardValuePaise())
                .status("ACTIVE")
                .validUntil(OffsetDateTime.now().plusDays(catalogItem.getValidityDays()))
                .build();

        return toVoucherDto(voucherRepository.save(voucher));
    }

    /**
     * Fetches all vouchers owned by a customer.
     */
    @Transactional(readOnly = true)
    public List<CustomerRewardVoucherDto> getCustomerVouchers(UUID tenantId, UUID customerId) {
        return voucherRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId).stream()
                .map(this::toVoucherDto)
                .toList();
    }

    /**
     * Cashier / Billing counter consumes a reward voucher against a jewellery bill.
     */
    @Transactional
    public CustomerRewardVoucherDto consumeVoucher(UUID tenantId, String voucherCode, String billReference) {
        CustomerRewardVoucher voucher = voucherRepository.findByTenantIdAndVoucherCode(tenantId, voucherCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Voucher not found: " + voucherCode));

        if (!"ACTIVE".equalsIgnoreCase(voucher.getStatus())) {
            throw new IllegalStateException("Voucher is not in ACTIVE status: " + voucher.getStatus());
        }
        if (voucher.getValidUntil().isBefore(OffsetDateTime.now())) {
            voucher.setStatus("EXPIRED");
            voucherRepository.save(voucher);
            throw new IllegalStateException("Voucher has expired on " + voucher.getValidUntil());
        }

        voucher.setStatus("REDEEMED");
        voucher.setRedeemedAt(OffsetDateTime.now());
        voucher.setRedeemedBillRef(billReference);

        return toVoucherDto(voucherRepository.save(voucher));
    }

    public LoyaltyTierDto toTierDto(LoyaltyTier tier) {
        return LoyaltyTierDto.builder()
                .id(tier.getId())
                .tierCode(tier.getTierCode())
                .tierName(tier.getTierName())
                .minPointsRequired(tier.getMinPointsRequired())
                .pointsMultiplier(tier.getPointsMultiplier())
                .perksDescription(tier.getPerksDescription())
                .badgeColor(tier.getBadgeColor())
                .displayOrder(tier.getDisplayOrder())
                .isActive(tier.getIsActive())
                .build();
    }

    public PointsLedgerEntryDto toLedgerDto(PointsLedger ledger) {
        return PointsLedgerEntryDto.builder()
                .id(ledger.getId())
                .customerId(ledger.getCustomerId())
                .entryType(ledger.getEntryType())
                .points(ledger.getPoints())
                .balanceAfter(ledger.getBalanceAfter())
                .sourceReferenceType(ledger.getSourceReferenceType())
                .sourceReferenceId(ledger.getSourceReferenceId())
                .description(ledger.getDescription())
                .expiresAt(ledger.getExpiresAt())
                .createdAt(ledger.getCreatedAt())
                .build();
    }

    public RewardCatalogItemDto toCatalogDto(RewardCatalog item) {
        return RewardCatalogItemDto.builder()
                .id(item.getId())
                .rewardCode(item.getRewardCode())
                .title(item.getTitle())
                .description(item.getDescription())
                .category(item.getCategory())
                .pointsCost(item.getPointsCost())
                .rewardValuePaise(item.getRewardValuePaise())
                .minBillAmountPaise(item.getMinBillAmountPaise())
                .validityDays(item.getValidityDays())
                .stockQuantity(item.getStockQuantity())
                .isActive(item.getIsActive())
                .build();
    }

    public CustomerRewardVoucherDto toVoucherDto(CustomerRewardVoucher voucher) {
        return CustomerRewardVoucherDto.builder()
                .id(voucher.getId())
                .voucherCode(voucher.getVoucherCode())
                .rewardTitle(voucher.getRewardCatalog().getTitle())
                .category(voucher.getRewardCatalog().getCategory())
                .pointsSpent(voucher.getPointsSpent())
                .discountAmountPaise(voucher.getDiscountAmountPaise())
                .status(voucher.getStatus())
                .validUntil(voucher.getValidUntil())
                .redeemedAt(voucher.getRedeemedAt())
                .redeemedBillRef(voucher.getRedeemedBillRef())
                .createdAt(voucher.getCreatedAt())
                .build();
    }
}

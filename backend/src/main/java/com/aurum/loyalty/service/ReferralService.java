package com.aurum.loyalty.service;

import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.loyalty.api.LoyaltyDtos.CustomerReferralSummaryDto;
import com.aurum.loyalty.api.LoyaltyDtos.ReferralTreeDto;
import com.aurum.loyalty.domain.ReferralTree;
import com.aurum.loyalty.repo.ReferralTreeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReferralService {

    private final ReferralTreeRepository referralTreeRepository;
    private final CustomerRepository customerRepository;
    private final LoyaltyService loyaltyService;

    public static final long REFERRER_QUALIFY_BONUS = 250L;
    public static final long REFEREE_QUALIFY_BONUS = 100L;

    /**
     * Registers a new referral relationship when a referee signs up with a referral code.
     */
    @Transactional
    public Optional<ReferralTree> registerReferral(UUID tenantId, Customer refereeCustomer, String referralCodeUsed) {
        if (referralCodeUsed == null || referralCodeUsed.isBlank()) {
            return Optional.empty();
        }

        Optional<Customer> referrerOpt = customerRepository.findByTenantIdAndReferralCode(tenantId, referralCodeUsed.trim().toUpperCase());
        if (referrerOpt.isEmpty() || referrerOpt.get().getId().equals(refereeCustomer.getId())) {
            log.warn("Invalid referral code {} for referee {}", referralCodeUsed, refereeCustomer.getId());
            return Optional.empty();
        }

        Customer referrer = referrerOpt.get();

        // Avoid duplicate tree mapping
        if (referralTreeRepository.findByTenantIdAndRefereeCustomerId(tenantId, refereeCustomer.getId()).isPresent()) {
            return Optional.empty();
        }

        ReferralTree treeNode = ReferralTree.builder()
                .tenantId(tenantId)
                .referrerCustomerId(referrer.getId())
                .refereeCustomerId(refereeCustomer.getId())
                .referralCodeUsed(referralCodeUsed.trim().toUpperCase())
                .level(1)
                .status("REGISTERED")
                .referrerRewardPoints(0L)
                .refereeRewardPoints(0L)
                .build();

        ReferralTree saved = referralTreeRepository.save(treeNode);
        log.info("Registered referral: referrer {} referred referee {}", referrer.getId(), refereeCustomer.getId());
        return Optional.of(saved);
    }

    /**
     * Qualifies a referral when the referee makes their first deposit / scheme enrolment payment.
     * Credits loyalty bonus points to both referrer and referee!
     */
    @Transactional
    public boolean qualifyReferral(UUID tenantId, UUID refereeCustomerId) {
        Optional<ReferralTree> treeOpt = referralTreeRepository.findByTenantIdAndRefereeCustomerId(tenantId, refereeCustomerId);
        if (treeOpt.isEmpty()) {
            return false;
        }

        ReferralTree tree = treeOpt.get();
        if ("QUALIFIED".equalsIgnoreCase(tree.getStatus()) || "REWARDED".equalsIgnoreCase(tree.getStatus())) {
            return false; // Already rewarded
        }

        tree.setStatus("QUALIFIED");
        tree.setQualifiedAt(OffsetDateTime.now());
        tree.setReferrerRewardPoints(REFERRER_QUALIFY_BONUS);
        tree.setRefereeRewardPoints(REFEREE_QUALIFY_BONUS);
        referralTreeRepository.save(tree);

        // Credit Referrer bonus points
        loyaltyService.awardPoints(
                tenantId,
                tree.getReferrerCustomerId(),
                REFERRER_QUALIFY_BONUS,
                "BONUS",
                "REFERRAL_BONUS",
                refereeCustomerId.toString(),
                "Referral bonus: Friend completed their first savings deposit!",
                null,
                null
        );

        // Credit Referee welcome bonus points
        loyaltyService.awardPoints(
                tenantId,
                refereeCustomerId,
                REFEREE_QUALIFY_BONUS,
                "BONUS",
                "REFERRAL_BONUS",
                tree.getReferrerCustomerId().toString(),
                "Welcome bonus: Completed first deposit using referral code!",
                null,
                null
        );

        log.info("Referral qualified for referee {}. Awarded {} pts to referrer {}",
                refereeCustomerId, REFERRER_QUALIFY_BONUS, tree.getReferrerCustomerId());
        return true;
    }

    /**
     * Retrieves referral scorecard for a customer.
     */
    @Transactional(readOnly = true)
    public CustomerReferralSummaryDto getReferralSummary(UUID tenantId, UUID customerId) {
        Customer customer = customerRepository.findByTenantIdAndId(tenantId, customerId).orElse(null);
        String myCode = customer != null ? customer.getReferralCode() : "";

        long totalCount = referralTreeRepository.countByTenantIdAndReferrerCustomerId(tenantId, customerId);
        long qualifiedCount = referralTreeRepository.countByTenantIdAndReferrerCustomerIdAndStatus(tenantId, customerId, "QUALIFIED");

        List<ReferralTree> referrals = referralTreeRepository.findByTenantIdAndReferrerCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
        List<ReferralTreeDto> referralDtos = referrals.stream().map(r -> {
            Customer refCust = customerRepository.findByTenantIdAndId(tenantId, r.getRefereeCustomerId()).orElse(null);
            String name = refCust != null ? refCust.getName() : "Referred Friend";
            String phone = refCust != null && refCust.getPhone().length() >= 4 
                    ? "XXXXXX" + refCust.getPhone().substring(refCust.getPhone().length() - 4)
                    : "XXXX";
            return ReferralTreeDto.builder()
                    .id(r.getId())
                    .referrerCustomerId(r.getReferrerCustomerId())
                    .refereeCustomerId(r.getRefereeCustomerId())
                    .refereeName(name)
                    .refereePhone(phone)
                    .referralCodeUsed(r.getReferralCodeUsed())
                    .level(r.getLevel())
                    .status(r.getStatus())
                    .referrerRewardPoints(r.getReferrerRewardPoints())
                    .refereeRewardPoints(r.getRefereeRewardPoints())
                    .createdAt(r.getCreatedAt())
                    .build();
        }).toList();

        long totalPoints = referralDtos.stream()
                .mapToLong(ReferralTreeDto::getReferrerRewardPoints)
                .sum();

        return CustomerReferralSummaryDto.builder()
                .referralCode(myCode)
                .totalReferredCount(totalCount)
                .qualifiedReferredCount(qualifiedCount)
                .totalPointsEarnedFromReferrals(totalPoints)
                .referrals(referralDtos)
                .build();
    }
}

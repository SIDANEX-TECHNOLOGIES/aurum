package com.aurum.loyalty.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.aurum.loyalty.api.LoyaltyDtos.CustomerLoyaltyAccountDto;
import com.aurum.loyalty.api.LoyaltyDtos.ScratchCardDto;
import com.aurum.loyalty.api.LoyaltyDtos.ScratchCardResultDto;
import com.aurum.loyalty.domain.ScratchCard;
import com.aurum.loyalty.repo.ScratchCardRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScratchCardService {

    private final ScratchCardRepository scratchCardRepository;
    private final LoyaltyService loyaltyService;
    private final SecureRandom random = new SecureRandom();

    /**
     * Issues a digital scratch card to a customer upon an event (e.g. timely instalment payment).
     */
    @Transactional
    public ScratchCard issueScratchCard(UUID tenantId, UUID customerId, String triggerEvent,
                                        String title, long minPoints, long maxPoints, int validityDays) {
        long pointsSpan = Math.max(1, maxPoints - minPoints + 1);
        long rewardPoints = minPoints + random.nextLong(pointsSpan);

        ScratchCard card = ScratchCard.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .cardTitle(title != null ? title : "Lucky Gold Reward")
                .triggerEvent(triggerEvent != null ? triggerEvent : "TIMELY_INSTALMENT")
                .pointsReward(rewardPoints)
                .isScratched(false)
                .expiresAt(OffsetDateTime.now().plusDays(validityDays > 0 ? validityDays : 30))
                .build();

        ScratchCard saved = scratchCardRepository.save(card);
        log.info("Issued scratch card {} for customer {} with reward {} pts", saved.getId(), customerId, rewardPoints);
        return saved;
    }

    /**
     * Customer scratches the digital card to reveal reward and credit points to loyalty wallet.
     */
    @Transactional
    public ScratchCardResultDto scratchCard(UUID tenantId, UUID customerId, UUID cardId) {
        ScratchCard card = scratchCardRepository.findByTenantIdAndId(tenantId, cardId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scratch card not found: " + cardId));

        if (!card.getCustomerId().equals(customerId)) {
            throw new IllegalArgumentException("Card does not belong to customer");
        }

        if (card.getIsScratched()) {
            CustomerLoyaltyAccountDto acc = loyaltyService.getAccountSummary(tenantId, customerId);
            return ScratchCardResultDto.builder()
                    .cardId(card.getId())
                    .pointsReward(card.getPointsReward())
                    .updatedTotalBalance(acc.getTotalPointsBalance())
                    .message("Card has already been scratched!")
                    .build();
        }

        if (card.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new IllegalStateException("Scratch card has expired on " + card.getExpiresAt());
        }

        // Scratch card and credit reward points
        card.setIsScratched(true);
        card.setScratchedAt(OffsetDateTime.now());
        scratchCardRepository.save(card);

        loyaltyService.awardPoints(
                tenantId,
                customerId,
                card.getPointsReward(),
                "BONUS",
                "SCRATCH_CARD",
                card.getId().toString(),
                "Lucky Scratch Card reward: " + card.getCardTitle(),
                null,
                null
        );

        CustomerLoyaltyAccountDto updatedAccount = loyaltyService.getAccountSummary(tenantId, customerId);

        return ScratchCardResultDto.builder()
                .cardId(card.getId())
                .pointsReward(card.getPointsReward())
                .updatedTotalBalance(updatedAccount.getTotalPointsBalance())
                .message(String.format("Congratulations! You won %d bonus loyalty points!", card.getPointsReward()))
                .build();
    }

    /**
     * Lists all scratch cards for a customer.
     */
    @Transactional(readOnly = true)
    public List<ScratchCardDto> getCustomerScratchCards(UUID tenantId, UUID customerId) {
        return scratchCardRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId).stream()
                .map(this::toDto)
                .toList();
    }

    public ScratchCardDto toDto(ScratchCard card) {
        return ScratchCardDto.builder()
                .id(card.getId())
                .cardTitle(card.getCardTitle())
                .triggerEvent(card.getTriggerEvent())
                .pointsReward(card.getIsScratched() ? card.getPointsReward() : 0L) // Hide points until scratched!
                .isScratched(card.getIsScratched())
                .scratchedAt(card.getScratchedAt())
                .expiresAt(card.getExpiresAt())
                .createdAt(card.getCreatedAt())
                .build();
    }
}

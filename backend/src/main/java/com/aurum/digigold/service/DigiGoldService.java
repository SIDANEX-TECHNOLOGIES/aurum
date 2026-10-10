package com.aurum.digigold.service;

import com.aurum.digigold.api.DigiGoldDtos;
import com.aurum.digigold.domain.CustomerMetalWallet;
import com.aurum.digigold.domain.DigiGoldSellPayout;
import com.aurum.digigold.domain.DigiGoldSip;
import com.aurum.digigold.domain.WalletLedger;
import com.aurum.digigold.repo.CustomerMetalWalletRepository;
import com.aurum.digigold.repo.DigiGoldSellPayoutRepository;
import com.aurum.digigold.repo.DigiGoldSipRepository;
import com.aurum.digigold.repo.WalletLedgerRepository;
import com.aurum.digigold.service.provider.DigiGoldQuote;
import com.aurum.digigold.service.provider.MockDigiGoldProvider;
import com.aurum.rates.domain.MetalRate;
import com.aurum.rates.repo.MetalRateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DigiGoldService {

    private final CustomerMetalWalletRepository walletRepository;
    private final WalletLedgerRepository ledgerRepository;
    private final DigiGoldSipRepository sipRepository;
    private final DigiGoldSellPayoutRepository payoutRepository;
    private final MetalRateRepository metalRateRepository;
    private final MockDigiGoldProvider digiGoldProvider;

    @Transactional(readOnly = true)
    public DigiGoldDtos.DigiQuoteResponse getQuote(UUID tenantId, DigiGoldDtos.DigiQuoteRequest req) {
        String metal = req.getMetal().toUpperCase();
        String qType = req.getQuoteType().toUpperCase();
        String purity = metal.equals("SILVER") ? "999" : "24K";

        long liveRate = getLiveRate(tenantId, metal, purity, qType);

        DigiGoldQuote quote = digiGoldProvider.generateQuote(
                tenantId, metal, qType, req.getAmountPaise(), req.getGrams(), liveRate
        );

        long secondsRemaining = Math.max(0, Duration.between(OffsetDateTime.now(), quote.getExpiresAt()).getSeconds());

        return DigiGoldDtos.DigiQuoteResponse.builder()
                .quoteId(quote.getQuoteId())
                .metal(quote.getMetal())
                .grams(quote.getGrams())
                .ratePaisePerGram(quote.getRatePaisePerGram())
                .totalPaise(quote.getTotalPaise())
                .quoteType(quote.getQuoteType())
                .expiresAt(quote.getExpiresAt())
                .secondsRemaining(secondsRemaining)
                .build();
    }

    @Transactional
    public CustomerMetalWallet getOrCreateWallet(UUID tenantId, UUID customerId) {
        return walletRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .orElseGet(() -> {
                    CustomerMetalWallet wallet = CustomerMetalWallet.builder()
                            .tenantId(tenantId)
                            .customerId(customerId)
                            .goldBalanceGrams(BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP))
                            .silverBalanceGrams(BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP))
                            .disclaimerAccepted(false)
                            .build();
                    return walletRepository.save(wallet);
                });
    }

    @Transactional
    public void acceptDisclaimer(UUID tenantId, UUID customerId) {
        CustomerMetalWallet wallet = getOrCreateWallet(tenantId, customerId);
        wallet.setDisclaimerAccepted(true);
        wallet.setDisclaimerAcceptedAt(OffsetDateTime.now());
        walletRepository.save(wallet);
    }

    @Transactional(readOnly = true)
    public DigiGoldDtos.WalletHoldingsResponse getHoldings(UUID tenantId, UUID customerId) {
        CustomerMetalWallet wallet = getOrCreateWallet(tenantId, customerId);

        long goldSellRate = getLiveRate(tenantId, "GOLD", "24K", "BUY"); // if customer sells, shop buy rate
        long silverSellRate = getLiveRate(tenantId, "SILVER", "999", "BUY");

        long goldValuation = wallet.getGoldBalanceGrams().multiply(BigDecimal.valueOf(goldSellRate))
                .setScale(0, RoundingMode.HALF_UP).longValue();
        long silverValuation = wallet.getSilverBalanceGrams().multiply(BigDecimal.valueOf(silverSellRate))
                .setScale(0, RoundingMode.HALF_UP).longValue();

        // Calculate average purchase price from ledger BUY entries
        List<WalletLedger> entries = ledgerRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
        long totalGoldBuyPaise = 0L;
        BigDecimal totalGoldBuyGrams = BigDecimal.ZERO;

        for (WalletLedger e : entries) {
            if ("GOLD".equalsIgnoreCase(e.getMetal()) && ("BUY".equalsIgnoreCase(e.getEntryType()) || "SIP".equalsIgnoreCase(e.getEntryType()))) {
                totalGoldBuyPaise += e.getTotalPaise();
                totalGoldBuyGrams = totalGoldBuyGrams.add(e.getAmountGrams());
            }
        }

        long avgGoldBuyRate = totalGoldBuyGrams.compareTo(BigDecimal.ZERO) > 0
                ? BigDecimal.valueOf(totalGoldBuyPaise).divide(totalGoldBuyGrams, 0, RoundingMode.HALF_UP).longValue()
                : goldSellRate;

        long goldPnl = goldValuation - wallet.getGoldBalanceGrams().multiply(BigDecimal.valueOf(avgGoldBuyRate))
                .setScale(0, RoundingMode.HALF_UP).longValue();

        return DigiGoldDtos.WalletHoldingsResponse.builder()
                .walletId(wallet.getId())
                .customerId(customerId)
                .goldGrams(wallet.getGoldBalanceGrams())
                .silverGrams(wallet.getSilverBalanceGrams())
                .currentGoldRatePaise(goldSellRate)
                .currentSilverRatePaise(silverSellRate)
                .goldValuationPaise(goldValuation)
                .silverValuationPaise(silverValuation)
                .totalPortfolioValuationPaise(goldValuation + silverValuation)
                .averageGoldBuyRatePaise(avgGoldBuyRate)
                .goldProfitLossPaise(goldPnl)
                .disclaimerAccepted(Boolean.TRUE.equals(wallet.getDisclaimerAccepted()))
                .disclaimerAcceptedAt(wallet.getDisclaimerAcceptedAt())
                .build();
    }

    @Transactional
    public DigiGoldDtos.WalletHoldingsResponse buyMetal(UUID tenantId, UUID customerId, DigiGoldDtos.BuyDigiMetalRequest req) {
        CustomerMetalWallet wallet = getOrCreateWallet(tenantId, customerId);
        if (!Boolean.TRUE.equals(wallet.getDisclaimerAccepted())) {
            throw new IllegalStateException("Regulatory disclaimer must be accepted before purchasing digital metal");
        }

        DigiGoldQuote quote = digiGoldProvider.getValidQuote(req.getQuoteId());
        digiGoldProvider.executeBuy(tenantId, customerId, quote.getQuoteId(), quote.getGrams(), quote.getTotalPaise());

        boolean isGold = "GOLD".equalsIgnoreCase(quote.getMetal());
        BigDecimal newBalance;

        if (isGold) {
            newBalance = wallet.getGoldBalanceGrams().add(quote.getGrams()).setScale(3, RoundingMode.HALF_UP);
            wallet.setGoldBalanceGrams(newBalance);
        } else {
            newBalance = wallet.getSilverBalanceGrams().add(quote.getGrams()).setScale(3, RoundingMode.HALF_UP);
            wallet.setSilverBalanceGrams(newBalance);
        }
        walletRepository.save(wallet);

        // Append to immutable wallet_ledger
        WalletLedger ledgerEntry = WalletLedger.builder()
                .tenantId(tenantId)
                .walletId(wallet.getId())
                .customerId(customerId)
                .metal(quote.getMetal())
                .entryType("BUY")
                .amountGrams(quote.getGrams())
                .ratePaisePerGram(quote.getRatePaisePerGram())
                .totalPaise(quote.getTotalPaise())
                .balanceAfterGrams(newBalance)
                .referenceId(req.getPaymentTransactionId() != null ? req.getPaymentTransactionId().toString() : quote.getQuoteId())
                .notes("Purchased " + quote.getGrams() + "g " + quote.getMetal() + " at ₹" + (quote.getRatePaisePerGram() / 100) + "/g")
                .build();
        ledgerRepository.save(ledgerEntry);

        log.info("Digi Buy successful: customer={} metal={} grams={} newBalance={}", customerId, quote.getMetal(), quote.getGrams(), newBalance);
        return getHoldings(tenantId, customerId);
    }

    @Transactional
    public DigiGoldDtos.SellPayoutResponse sellMetal(UUID tenantId, UUID customerId, DigiGoldDtos.SellDigiMetalRequest req) {
        CustomerMetalWallet wallet = getOrCreateWallet(tenantId, customerId);
        DigiGoldQuote quote = digiGoldProvider.getValidQuote(req.getQuoteId());

        boolean isGold = "GOLD".equalsIgnoreCase(quote.getMetal());
        BigDecimal currentBalance = isGold ? wallet.getGoldBalanceGrams() : wallet.getSilverBalanceGrams();

        if (currentBalance.compareTo(quote.getGrams()) < 0) {
            throw new IllegalArgumentException("Insufficient metal balance. Available: " + currentBalance + "g, Requested: " + quote.getGrams() + "g");
        }

        digiGoldProvider.executeSell(tenantId, customerId, quote.getQuoteId(), quote.getGrams(), quote.getTotalPaise());

        BigDecimal newBalance = currentBalance.subtract(quote.getGrams()).setScale(3, RoundingMode.HALF_UP);
        if (isGold) {
            wallet.setGoldBalanceGrams(newBalance);
        } else {
            wallet.setSilverBalanceGrams(newBalance);
        }
        walletRepository.save(wallet);

        // Append to immutable wallet_ledger
        WalletLedger ledgerEntry = WalletLedger.builder()
                .tenantId(tenantId)
                .walletId(wallet.getId())
                .customerId(customerId)
                .metal(quote.getMetal())
                .entryType("SELL")
                .amountGrams(quote.getGrams().negate())
                .ratePaisePerGram(quote.getRatePaisePerGram())
                .totalPaise(quote.getTotalPaise())
                .balanceAfterGrams(newBalance)
                .referenceId(quote.getQuoteId())
                .notes("Sold " + quote.getGrams() + "g " + quote.getMetal() + " for ₹" + (quote.getTotalPaise() / 100))
                .build();
        ledgerRepository.save(ledgerEntry);

        // Record sell payout request
        DigiGoldSellPayout payout = DigiGoldSellPayout.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .metal(quote.getMetal())
                .grams(quote.getGrams())
                .ratePaisePerGram(quote.getRatePaisePerGram())
                .amountPaise(quote.getTotalPaise())
                .payoutChannel(req.getPayoutChannel().toUpperCase())
                .payoutDetails(req.getPayoutDetails())
                .status("PENDING")
                .referenceId(quote.getQuoteId())
                .build();
        payout = payoutRepository.save(payout);

        return mapToPayoutResponse(payout);
    }

    @Transactional(readOnly = true)
    public Page<WalletLedger> getLedgerEntries(UUID tenantId, UUID customerId, Pageable pageable) {
        return ledgerRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId, pageable);
    }

    // --- SIP (Recurring Accumulator) ---

    @Transactional
    public DigiGoldDtos.SipResponse createSip(UUID tenantId, UUID customerId, DigiGoldDtos.CreateSipRequest req) {
        DigiGoldSip sip = DigiGoldSip.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .metal(req.getMetal().toUpperCase())
                .amountPaise(req.getAmountPaise())
                .frequency(req.getFrequency().toUpperCase())
                .status("ACTIVE")
                .nextRunDate(LocalDate.now().plusDays(1))
                .totalInvestedPaise(0L)
                .totalGramsAccumulated(BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP))
                .executionsCount(0)
                .build();
        sip = sipRepository.save(sip);
        return mapToSipResponse(sip);
    }

    @Transactional(readOnly = true)
    public List<DigiGoldDtos.SipResponse> getCustomerSips(UUID tenantId, UUID customerId) {
        return sipRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId)
                .stream().map(this::mapToSipResponse).toList();
    }

    @Transactional
    public DigiGoldDtos.SipResponse updateSipStatus(UUID tenantId, UUID sipId, UUID customerId, String newStatus) {
        DigiGoldSip sip = sipRepository.findById(sipId)
                .orElseThrow(() -> new IllegalArgumentException("SIP not found"));
        if (!sip.getTenantId().equals(tenantId) || !sip.getCustomerId().equals(customerId)) {
            throw new IllegalArgumentException("SIP access forbidden");
        }
        sip.setStatus(newStatus.toUpperCase());
        sip = sipRepository.save(sip);
        return mapToSipResponse(sip);
    }

    @Scheduled(cron = "0 0 6 * * *") // Daily at 6:00 AM
    @Transactional
    public void executeDailySips() {
        LocalDate today = LocalDate.now();
        List<DigiGoldSip> dueSips = sipRepository.findAll().stream()
                .filter(s -> "ACTIVE".equalsIgnoreCase(s.getStatus()) && !s.getNextRunDate().isAfter(today))
                .toList();

        for (DigiGoldSip sip : dueSips) {
            try {
                processSingleSipExecution(sip);
            } catch (Exception e) {
                log.error("Failed to execute SIP id={}: {}", sip.getId(), e.getMessage());
            }
        }
    }

    private void processSingleSipExecution(DigiGoldSip sip) {
        long liveRate = getLiveRate(sip.getTenantId(), sip.getMetal(), "24K", "SELL");
        BigDecimal grams = BigDecimal.valueOf(sip.getAmountPaise())
                .divide(BigDecimal.valueOf(liveRate), 3, RoundingMode.HALF_UP);

        CustomerMetalWallet wallet = getOrCreateWallet(sip.getTenantId(), sip.getCustomerId());
        boolean isGold = "GOLD".equalsIgnoreCase(sip.getMetal());
        BigDecimal newBalance = (isGold ? wallet.getGoldBalanceGrams() : wallet.getSilverBalanceGrams()).add(grams);

        if (isGold) {
            wallet.setGoldBalanceGrams(newBalance);
        } else {
            wallet.setSilverBalanceGrams(newBalance);
        }
        walletRepository.save(wallet);

        WalletLedger ledger = WalletLedger.builder()
                .tenantId(sip.getTenantId())
                .walletId(wallet.getId())
                .customerId(sip.getCustomerId())
                .metal(sip.getMetal())
                .entryType("SIP")
                .amountGrams(grams)
                .ratePaisePerGram(liveRate)
                .totalPaise(sip.getAmountPaise())
                .balanceAfterGrams(newBalance)
                .referenceId("SIP-" + sip.getId().toString().substring(0, 8))
                .notes("SIP execution #" + (sip.getExecutionsCount() + 1))
                .build();
        ledgerRepository.save(ledger);

        sip.setExecutionsCount(sip.getExecutionsCount() + 1);
        sip.setTotalInvestedPaise(sip.getTotalInvestedPaise() + sip.getAmountPaise());
        sip.setTotalGramsAccumulated(sip.getTotalGramsAccumulated().add(grams));
        sip.setNextRunDate(calculateNextRunDate(sip.getNextRunDate(), sip.getFrequency()));
        sipRepository.save(sip);

        log.info("Executed SIP: id={} customer={} grams={} nextRun={}", sip.getId(), sip.getCustomerId(), grams, sip.getNextRunDate());
    }

    private LocalDate calculateNextRunDate(LocalDate current, String frequency) {
        return switch (frequency.toUpperCase()) {
            case "DAILY" -> current.plusDays(1);
            case "WEEKLY" -> current.plusWeeks(1);
            case "MONTHLY" -> current.plusMonths(1);
            default -> current.plusMonths(1);
        };
    }

    // --- Admin Payout Reviews ---

    @Transactional(readOnly = true)
    public Page<DigiGoldDtos.SellPayoutResponse> getPayouts(UUID tenantId, String status, Pageable pageable) {
        Page<DigiGoldSellPayout> page = (status != null && !status.equalsIgnoreCase("ALL"))
                ? payoutRepository.findByTenantIdAndStatusOrderByCreatedAtDesc(tenantId, status.toUpperCase(), pageable)
                : payoutRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        return page.map(this::mapToPayoutResponse);
    }

    @Transactional
    public DigiGoldDtos.SellPayoutResponse reviewPayout(UUID tenantId, UUID payoutId, DigiGoldDtos.ReviewPayoutRequest req, UUID reviewerId) {
        DigiGoldSellPayout payout = payoutRepository.findById(payoutId)
                .orElseThrow(() -> new IllegalArgumentException("Payout not found"));
        if (!payout.getTenantId().equals(tenantId)) {
            throw new IllegalArgumentException("Payout access forbidden");
        }

        String action = req.getAction().toUpperCase();
        if ("APPROVE".equals(action)) {
            payout.setStatus("APPROVED");
        } else if ("PROCESS".equals(action)) {
            payout.setStatus("PROCESSED");
            payout.setReferenceId(req.getReferenceId());
        } else if ("REJECT".equals(action)) {
            payout.setStatus("REJECTED");
            payout.setRejectionReason(req.getRejectionReason());
            // Refund metal back to wallet
            CustomerMetalWallet wallet = getOrCreateWallet(tenantId, payout.getCustomerId());
            boolean isGold = "GOLD".equalsIgnoreCase(payout.getMetal());
            BigDecimal refundBalance = (isGold ? wallet.getGoldBalanceGrams() : wallet.getSilverBalanceGrams()).add(payout.getGrams());
            if (isGold) wallet.setGoldBalanceGrams(refundBalance);
            else wallet.setSilverBalanceGrams(refundBalance);
            walletRepository.save(wallet);

            WalletLedger refundLedger = WalletLedger.builder()
                    .tenantId(tenantId)
                    .walletId(wallet.getId())
                    .customerId(payout.getCustomerId())
                    .metal(payout.getMetal())
                    .entryType("REFUND")
                    .amountGrams(payout.getGrams())
                    .ratePaisePerGram(payout.getRatePaisePerGram())
                    .totalPaise(payout.getAmountPaise())
                    .balanceAfterGrams(refundBalance)
                    .referenceId(payout.getId().toString())
                    .notes("Sell payout rejected; metal refunded: " + req.getRejectionReason())
                    .build();
            ledgerRepository.save(refundLedger);
        }

        payout.setReviewedBy(reviewerId);
        payout.setReviewedAt(OffsetDateTime.now());
        payout = payoutRepository.save(payout);
        return mapToPayoutResponse(payout);
    }

    private long getLiveRate(UUID tenantId, String metal, String purity, String direction) {
        return metalRateRepository.findLatestByTenantAndMetalAndPurity(tenantId, metal, purity)
                .map(r -> "BUY".equalsIgnoreCase(direction) ? r.getBuyRatePaise() : r.getSellRatePaise())
                .orElse(metal.equalsIgnoreCase("SILVER") ? 9450L : 745000L);
    }

    private DigiGoldDtos.SipResponse mapToSipResponse(DigiGoldSip s) {
        return DigiGoldDtos.SipResponse.builder()
                .id(s.getId())
                .customerId(s.getCustomerId())
                .metal(s.getMetal())
                .amountPaise(s.getAmountPaise())
                .frequency(s.getFrequency())
                .status(s.getStatus())
                .nextRunDate(s.getNextRunDate())
                .totalInvestedPaise(s.getTotalInvestedPaise())
                .totalGramsAccumulated(s.getTotalGramsAccumulated())
                .executionsCount(s.getExecutionsCount())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private DigiGoldDtos.SellPayoutResponse mapToPayoutResponse(DigiGoldSellPayout p) {
        return DigiGoldDtos.SellPayoutResponse.builder()
                .id(p.getId())
                .customerId(p.getCustomerId())
                .metal(p.getMetal())
                .grams(p.getGrams())
                .ratePaisePerGram(p.getRatePaisePerGram())
                .amountPaise(p.getAmountPaise())
                .payoutChannel(p.getPayoutChannel())
                .payoutDetails(p.getPayoutDetails())
                .status(p.getStatus())
                .referenceId(p.getReferenceId())
                .reviewedAt(p.getReviewedAt())
                .rejectionReason(p.getRejectionReason())
                .createdAt(p.getCreatedAt())
                .build();
    }
}

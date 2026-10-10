package com.aurum.digigold.service.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class MockDigiGoldProvider implements DigiGoldProvider {

    // Active quotes store: quoteId -> DigiGoldQuote
    private final Map<String, DigiGoldQuote> quotes = new ConcurrentHashMap<>();
    // Consumed quotes for double-submit prevention
    private final Set<String> consumedQuotes = ConcurrentHashMap.newKeySet();

    @Override
    public DigiGoldQuote generateQuote(UUID tenantId, String metal, String quoteType, Long amountPaise, BigDecimal grams, Long liveRatePaise) {
        String m = metal.toUpperCase();
        String qType = quoteType.toUpperCase();
        long rate = liveRatePaise != null && liveRatePaise > 0 ? liveRatePaise : (m.equals("SILVER") ? 9450L : 745000L);

        BigDecimal calculatedGrams;
        long calculatedPaise;

        if (amountPaise != null && amountPaise > 0) {
            calculatedPaise = amountPaise;
            // grams = amountPaise / rate
            calculatedGrams = BigDecimal.valueOf(amountPaise)
                    .divide(BigDecimal.valueOf(rate), 3, RoundingMode.HALF_UP);
        } else if (grams != null && grams.compareTo(BigDecimal.ZERO) > 0) {
            calculatedGrams = grams.setScale(3, RoundingMode.HALF_UP);
            // paise = grams * rate
            calculatedPaise = calculatedGrams.multiply(BigDecimal.valueOf(rate))
                    .setScale(0, RoundingMode.HALF_UP).longValue();
        } else {
            throw new IllegalArgumentException("Either amountPaise or grams must be provided");
        }

        String quoteId = "QUOTE-" + m + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        DigiGoldQuote quote = DigiGoldQuote.builder()
                .quoteId(quoteId)
                .metal(m)
                .quoteType(qType)
                .grams(calculatedGrams)
                .ratePaisePerGram(rate)
                .totalPaise(calculatedPaise)
                .expiresAt(OffsetDateTime.now().plusSeconds(120)) // 2-minute lock window
                .build();

        quotes.put(quoteId, quote);
        log.info("Generated DigiQuote: id={} metal={} grams={} paise={} expiresAt={}",
                quoteId, m, calculatedGrams, calculatedPaise, quote.getExpiresAt());
        return quote;
    }

    public DigiGoldQuote getValidQuote(String quoteId) {
        if (consumedQuotes.contains(quoteId)) {
            throw new IllegalStateException("Quote has already been consumed. Duplicate transactions are rejected.");
        }
        DigiGoldQuote quote = quotes.get(quoteId);
        if (quote == null) {
            throw new IllegalArgumentException("Quote not found or invalid: " + quoteId);
        }
        if (OffsetDateTime.now().isAfter(quote.getExpiresAt())) {
            quotes.remove(quoteId);
            throw new IllegalStateException("Quote has expired. Please request a fresh live rate quote.");
        }
        return quote;
    }

    @Override
    public boolean executeBuy(UUID tenantId, UUID customerId, String quoteId, BigDecimal grams, Long amountPaise) {
        DigiGoldQuote quote = getValidQuote(quoteId);
        if (!"BUY".equalsIgnoreCase(quote.getQuoteType())) {
            throw new IllegalArgumentException("Quote is not a BUY quote");
        }
        consumedQuotes.add(quoteId);
        quotes.remove(quoteId);
        log.info("MockDigiGoldProvider: Buy executed for customer={} quoteId={} grams={}", customerId, quoteId, grams);
        return true;
    }

    @Override
    public boolean executeSell(UUID tenantId, UUID customerId, String quoteId, BigDecimal grams, Long amountPaise) {
        DigiGoldQuote quote = getValidQuote(quoteId);
        if (!"SELL".equalsIgnoreCase(quote.getQuoteType())) {
            throw new IllegalArgumentException("Quote is not a SELL quote");
        }
        consumedQuotes.add(quoteId);
        quotes.remove(quoteId);
        log.info("MockDigiGoldProvider: Sell executed for customer={} quoteId={} grams={}", customerId, quoteId, grams);
        return true;
    }

    @Override
    public BigDecimal getVaultBalance(UUID tenantId, String metal) {
        // Simulated physical vault holding in grams
        if ("SILVER".equalsIgnoreCase(metal)) {
            return new BigDecimal("500000.000"); // 500 kg
        }
        return new BigDecimal("50000.000"); // 50 kg
    }

    @Override
    public String getProviderName() {
        return "MOCK_VAULT";
    }
}

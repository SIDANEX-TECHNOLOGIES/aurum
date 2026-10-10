package com.aurum.digigold.service.provider;

import java.math.BigDecimal;
import java.util.UUID;

public interface DigiGoldProvider {

    DigiGoldQuote generateQuote(UUID tenantId, String metal, String quoteType, Long amountPaise, BigDecimal grams, Long liveRatePaise);

    boolean executeBuy(UUID tenantId, UUID customerId, String quoteId, BigDecimal grams, Long amountPaise);

    boolean executeSell(UUID tenantId, UUID customerId, String quoteId, BigDecimal grams, Long amountPaise);

    BigDecimal getVaultBalance(UUID tenantId, String metal);

    String getProviderName();
}

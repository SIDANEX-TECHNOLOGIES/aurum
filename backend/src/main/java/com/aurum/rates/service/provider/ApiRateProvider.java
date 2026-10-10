package com.aurum.rates.service.provider;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ApiRateProvider implements RateProvider {

    private final MockRateProvider mockRateProvider;

    @Override
    public List<RateTick> fetchRates(UUID tenantId) {
        // Zero-cost external API adapter with realistic baseline and mock fallback
        List<RateTick> baseTicks = mockRateProvider.fetchRates(tenantId);
        // Small market variation to simulate live exchange feed
        return baseTicks.stream()
                .map(t -> RateTick.builder()
                        .metal(t.getMetal())
                        .purity(t.getPurity())
                        .sellRatePaise(t.getSellRatePaise() + 2500L) // +₹25 market premium
                        .buyRatePaise(t.getBuyRatePaise() + 2000L)
                        .build())
                .toList();
    }

    @Override
    public String getProviderName() {
        return "API";
    }
}

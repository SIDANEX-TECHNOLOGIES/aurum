package com.aurum.rates.service.provider;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class MockRateProvider implements RateProvider {

    @Override
    public List<RateTick> fetchRates(UUID tenantId) {
        return List.of(
                RateTick.builder().metal("GOLD").purity("24K").sellRatePaise(745000L).buyRatePaise(725000L).build(),
                RateTick.builder().metal("GOLD").purity("22K").sellRatePaise(685000L).buyRatePaise(665000L).build(),
                RateTick.builder().metal("GOLD").purity("18K").sellRatePaise(560000L).buyRatePaise(540000L).build(),
                RateTick.builder().metal("SILVER").purity("999").sellRatePaise(9450L).buyRatePaise(9000L).build(),
                RateTick.builder().metal("SILVER").purity("925").sellRatePaise(8750L).buyRatePaise(8300L).build()
        );
    }

    @Override
    public String getProviderName() {
        return "MOCK";
    }
}

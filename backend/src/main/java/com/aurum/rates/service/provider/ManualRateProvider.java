package com.aurum.rates.service.provider;

import com.aurum.rates.domain.MetalRate;
import com.aurum.rates.repo.MetalRateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ManualRateProvider implements RateProvider {

    private final MetalRateRepository metalRateRepository;
    private final MockRateProvider mockRateProvider;

    @Override
    public List<RateTick> fetchRates(UUID tenantId) {
        List<MetalRate> current = metalRateRepository.findCurrentRatesForTenant(tenantId);
        if (current.isEmpty()) {
            return mockRateProvider.fetchRates(tenantId);
        }
        List<RateTick> ticks = new ArrayList<>();
        for (MetalRate r : current) {
            ticks.add(RateTick.builder()
                    .metal(r.getMetal())
                    .purity(r.getPurity())
                    .sellRatePaise(r.getSellRatePaise())
                    .buyRatePaise(r.getBuyRatePaise())
                    .build());
        }
        return ticks;
    }

    @Override
    public String getProviderName() {
        return "MANUAL";
    }
}

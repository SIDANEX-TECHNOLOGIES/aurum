package com.aurum.rates.service.provider;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class RateProviderFactory {

    private final ManualRateProvider manualRateProvider;
    private final ApiRateProvider apiRateProvider;
    private final MockRateProvider mockRateProvider;

    public RateProvider getProvider(String providerName) {
        if (providerName == null) return manualRateProvider;
        return switch (providerName.toUpperCase()) {
            case "MANUAL" -> manualRateProvider;
            case "API" -> apiRateProvider;
            case "MOCK" -> mockRateProvider;
            default -> manualRateProvider;
        };
    }
}

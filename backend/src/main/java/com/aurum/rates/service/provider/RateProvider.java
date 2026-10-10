package com.aurum.rates.service.provider;

import java.util.List;
import java.util.UUID;

public interface RateProvider {

    List<RateTick> fetchRates(UUID tenantId);

    String getProviderName();
}

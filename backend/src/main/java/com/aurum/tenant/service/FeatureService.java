package com.aurum.tenant.service;

import com.aurum.common.context.TenantContext;
import com.aurum.tenant.domain.FeatureKey;
import com.aurum.tenant.domain.TenantFeature;
import com.aurum.tenant.repo.TenantFeatureRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeatureService {

    private final TenantFeatureRepository tenantFeatureRepository;
    private final Map<String, Boolean> localCache = new ConcurrentHashMap<>();

    @Transactional(readOnly = true)
    public boolean isEnabled(UUID tenantId, FeatureKey key) {
        if (tenantId == null) {
            return false;
        }
        String cacheKey = tenantId + ":" + key.name();
        if (localCache.containsKey(cacheKey)) {
            return localCache.get(cacheKey);
        }

        boolean enabled = tenantFeatureRepository.findByTenantIdAndFeatureKey(tenantId, key)
                .map(TenantFeature::isEnabled)
                .orElse(false);

        localCache.put(cacheKey, enabled);
        return enabled;
    }

    public boolean isCurrentTenantFeatureEnabled(FeatureKey key) {
        return isEnabled(TenantContext.getTenantId(), key);
    }

    @Transactional
    public void setFeature(UUID tenantId, FeatureKey key, boolean enabled, Long limitValue) {
        Optional<TenantFeature> existing = tenantFeatureRepository.findByTenantIdAndFeatureKey(tenantId, key);
        TenantFeature feature;
        if (existing.isPresent()) {
            feature = existing.get();
            feature.setEnabled(enabled);
            feature.setLimitValue(limitValue);
        } else {
            feature = TenantFeature.builder()
                    .tenantId(tenantId)
                    .featureKey(key)
                    .enabled(enabled)
                    .limitValue(limitValue)
                    .build();
        }
        tenantFeatureRepository.save(feature);
        localCache.put(tenantId + ":" + key.name(), enabled);
    }

    public void clearCache() {
        localCache.clear();
    }
}

package com.aurum.tenant.service;

import com.aurum.tenant.domain.FeatureKey;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class FeatureNotEnabledException extends RuntimeException {
    private final FeatureKey featureKey;

    public FeatureNotEnabledException(FeatureKey featureKey) {
        super("Feature '" + featureKey + "' is not enabled for this tenant.");
        this.featureKey = featureKey;
    }

    public FeatureKey getFeatureKey() {
        return featureKey;
    }
}

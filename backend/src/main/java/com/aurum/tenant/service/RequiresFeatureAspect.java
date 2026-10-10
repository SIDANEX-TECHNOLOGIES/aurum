package com.aurum.tenant.service;

import com.aurum.common.context.TenantContext;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Aspect
@Component
@RequiredArgsConstructor
public class RequiresFeatureAspect {

    private final FeatureService featureService;

    @Before("@annotation(requiresFeature)")
    public void checkMethodFeature(RequiresFeature requiresFeature) {
        verifyFeature(requiresFeature);
    }

    @Before("@within(requiresFeature)")
    public void checkClassFeature(RequiresFeature requiresFeature) {
        verifyFeature(requiresFeature);
    }

    private void verifyFeature(RequiresFeature requiresFeature) {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null || !featureService.isEnabled(tenantId, requiresFeature.value())) {
            throw new FeatureNotEnabledException(requiresFeature.value());
        }
    }
}

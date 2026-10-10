package com.aurum.tenant.service;

import com.aurum.tenant.api.TenantConfigDto;
import com.aurum.tenant.api.TenantDto;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    private final com.aurum.tenant.repo.TenantBrandingRepository brandingRepository;
    private final com.aurum.tenant.repo.TenantFeatureRepository featureRepository;
    private final com.aurum.tenant.repo.TenantDomainRepository domainRepository;

    @Transactional(readOnly = true)
    public List<TenantDto> findAllTenants() {
        return tenantRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<TenantDto> findByCode(String code) {
        return tenantRepository.findByCode(code)
                .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public Optional<TenantConfigDto> getTenantConfigByCode(String code) {
        return tenantRepository.findByCode(code)
                .map(this::buildConfigDto);
    }

    @Transactional(readOnly = true)
    public Optional<TenantConfigDto> getTenantConfigByDomain(String host) {
        return domainRepository.findByDomain(host)
                .flatMap(d -> tenantRepository.findById(d.getTenantId()))
                .map(this::buildConfigDto);
    }

    @Transactional(readOnly = true)
    public Optional<TenantConfigDto> getTenantConfigById(UUID tenantId) {
        return tenantRepository.findById(tenantId)
                .map(this::buildConfigDto);
    }

    private TenantConfigDto buildConfigDto(Tenant tenant) {
        var branding = brandingRepository.findByTenantId(tenant.getId())
                .orElse(null);

        Map<String, Boolean> features = featureRepository.findByTenantId(tenant.getId()).stream()
                .collect(java.util.stream.Collectors.toMap(
                        f -> f.getFeatureKey().name(),
                        com.aurum.tenant.domain.TenantFeature::isEnabled,
                        (a, b) -> a
                ));

        return TenantConfigDto.builder()
                .tenantId(tenant.getId())
                .code(tenant.getCode())
                .name(tenant.getName())
                .displayName(branding != null ? branding.getDisplayName() : tenant.getName())
                .logoUrl(branding != null ? branding.getLogoUrl() : null)
                .iconUrl(branding != null ? branding.getIconUrl() : null)
                .splashUrl(branding != null ? branding.getSplashUrl() : null)
                .primaryColor(branding != null ? branding.getPrimaryColor() : "#D4AF37")
                .secondaryColor(branding != null ? branding.getSecondaryColor() : "#B8860B")
                .accentColor(branding != null ? branding.getAccentColor() : "#F5ECC8")
                .fontFamily(branding != null ? branding.getFontFamily() : "Outfit")
                .supportPhone(branding != null ? branding.getSupportPhone() : "+91 98765 43210")
                .supportEmail(branding != null ? branding.getSupportEmail() : "support@aurum.dev")
                .whatsappNumber(branding != null ? branding.getWhatsappNumber() : "+919876543210")
                .currency(branding != null ? branding.getCurrency() : "INR")
                .timezone(branding != null ? branding.getTimezone() : "Asia/Kolkata")
                .defaultLanguage(branding != null ? branding.getDefaultLanguage() : "en")
                .features(features)
                .build();
    }

    private TenantDto toDto(Tenant tenant) {
        return TenantDto.builder()
                .id(tenant.getId())
                .code(tenant.getCode())
                .name(tenant.getName())
                .status(tenant.getStatus())
                .createdAt(tenant.getCreatedAt())
                .build();
    }
}

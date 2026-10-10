package com.aurum.tenant.api;

import com.aurum.tenant.domain.FeatureKey;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

public final class SuperAdminDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateTenantPlatformRequest {
        @NotBlank(message = "Tenant code is required")
        private String code;

        @NotBlank(message = "Store name is required")
        private String name;

        private String primaryColor;
        private String accentColor;
        private String logoUrl;
        private String supportPhone;
        private String supportEmail;

        @NotBlank(message = "Owner name is required")
        private String ownerName;

        @NotBlank(message = "Owner phone is required")
        private String ownerPhone;

        private String ownerEmail;

        @NotBlank(message = "Owner password is required")
        private String ownerPassword;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateBrandingRequest {
        private String displayName;
        private String logoUrl;
        private String iconUrl;
        private String splashUrl;
        private String primaryColor;
        private String secondaryColor;
        private String accentColor;
        private String fontFamily;
        private String supportPhone;
        private String supportEmail;
        private String whatsappNumber;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToggleFeatureRequest {
        @NotNull(message = "Feature key is required")
        private FeatureKey featureKey;

        private boolean enabled;
        private Long limitValue;
    }
}

package com.aurum.tenant.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantConfigDto {
    private UUID tenantId;
    private String code;
    private String name;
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
    private String currency;
    private String timezone;
    private String defaultLanguage;
    private Map<String, Boolean> features;
}

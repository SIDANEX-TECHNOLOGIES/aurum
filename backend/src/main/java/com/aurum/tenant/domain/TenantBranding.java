package com.aurum.tenant.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tenant_branding")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantBranding {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, unique = true)
    private UUID tenantId;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "logo_url", length = 1024)
    private String logoUrl;

    @Column(name = "icon_url", length = 1024)
    private String iconUrl;

    @Column(name = "splash_url", length = 1024)
    private String splashUrl;

    @Column(name = "primary_color", nullable = false, length = 32)
    @Builder.Default
    private String primaryColor = "#D4AF37";

    @Column(name = "secondary_color", nullable = false, length = 32)
    @Builder.Default
    private String secondaryColor = "#B8860B";

    @Column(name = "accent_color", nullable = false, length = 32)
    @Builder.Default
    private String accentColor = "#F5ECC8";

    @Column(name = "font_family", nullable = false, length = 64)
    @Builder.Default
    private String fontFamily = "Outfit";

    @Column(name = "support_phone", length = 32)
    private String supportPhone;

    @Column(name = "support_email")
    private String supportEmail;

    @Column(name = "whatsapp_number", length = 32)
    private String whatsappNumber;

    @Column(nullable = false, length = 8)
    @Builder.Default
    private String currency = "INR";

    @Column(nullable = false, length = 64)
    @Builder.Default
    private String timezone = "Asia/Kolkata";

    @Column(name = "default_language", nullable = false, length = 8)
    @Builder.Default
    private String defaultLanguage = "en";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}

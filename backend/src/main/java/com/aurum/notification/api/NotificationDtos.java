package com.aurum.notification.api;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public class NotificationDtos {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DirectNotificationRequest {
        @NotBlank(message = "Channel is required (SMS, WHATSAPP, PUSH, EMAIL, IN_APP)")
        private String channel;

        @NotBlank(message = "Recipient destination is required (phone, email, or device token)")
        private String recipient;

        private UUID customerId;
        private String templateCode;
        private String language;
        private String title;
        private String message;
        private Map<String, String> templateVariables;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerPreferencesDto {
        private boolean allowSms;
        private boolean allowWhatsapp;
        private boolean allowPush;
        private boolean allowEmail;
        private String preferredLanguage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TemplateDto {
        private UUID id;
        private String templateCode;
        private String channel;
        private String language;
        private String title;
        private String bodyTemplate;
        private String metaVariables;
        private boolean active;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CampaignRequest {
        @NotBlank(message = "Campaign title is required")
        private String title;

        @NotBlank(message = "Channel is required")
        private String channel; // SMS, WHATSAPP, PUSH, EMAIL

        @NotBlank(message = "Target audience is required")
        private String targetAudience; // ALL_CUSTOMERS, ACTIVE_SCHEME_HOLDERS, OVERDUE_CUSTOMERS, HIGH_NET_WORTH

        @NotBlank(message = "Message body is required")
        private String messageBody;

        private OffsetDateTime scheduledAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CampaignResponse {
        private UUID id;
        private String title;
        private String channel;
        private String targetAudience;
        private String messageBody;
        private String status;
        private OffsetDateTime scheduledAt;
        private OffsetDateTime sentAt;
        private int totalRecipients;
        private int deliveredCount;
        private int failedCount;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NotificationLogResponse {
        private UUID id;
        private UUID customerId;
        private String recipientDestination;
        private String channel;
        private String templateCode;
        private String title;
        private String messageBody;
        private String deliveryStatus;
        private String externalMessageId;
        private String errorReason;
        private OffsetDateTime readAt;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InAppNotificationItem {
        private UUID id;
        private String title;
        private String message;
        private boolean read;
        private OffsetDateTime createdAt;
    }
}

package com.aurum.notification.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notification_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "campaign_id")
    private UUID campaignId;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "recipient_destination", nullable = false)
    private String recipientDestination;

    @Column(name = "channel", nullable = false, length = 20)
    private String channel; // SMS, WHATSAPP, PUSH, EMAIL, IN_APP

    @Column(name = "template_code", length = 50)
    private String templateCode;

    @Column(name = "title")
    private String title;

    @Column(name = "message_body", nullable = false, columnDefinition = "TEXT")
    private String messageBody;

    @Column(name = "delivery_status", nullable = false, length = 20)
    @Builder.Default
    private String deliveryStatus = "PENDING"; // PENDING, SENT, DELIVERED, FAILED

    @Column(name = "external_message_id", length = 100)
    private String externalMessageId;

    @Column(name = "error_reason")
    private String errorReason;

    @Column(name = "read_at")
    private OffsetDateTime readAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

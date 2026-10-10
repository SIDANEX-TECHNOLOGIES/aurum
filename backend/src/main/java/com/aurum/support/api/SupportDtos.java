package com.aurum.support.api;

import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SupportDtos {

    @Builder
    public record CreateTicketRequest(
            UUID customerId,
            String customerName,
            String customerPhone,
            String category, // PAYMENTS, SCHEME_PASSBOOK, KYC, DELIVERY, GENERAL
            String priority, // LOW, MEDIUM, HIGH, URGENT
            String subject,
            String description
    ) {}

    @Builder
    public record ReplyTicketRequest(
            String message,
            String cannedReplyCode
    ) {}

    @Builder
    public record UpdateTicketStatusRequest(
            String status, // OPEN, IN_PROGRESS, WAITING_ON_CUSTOMER, RESOLVED, CLOSED
            UUID assignedStaffId,
            String assignedStaffName
    ) {}

    @Builder
    public record RateTicketRequest(
            int rating // 1 to 5
    ) {}

    @Builder
    public record TicketMessageDto(
            UUID id,
            String senderType,
            UUID senderId,
            String senderName,
            String message,
            String createdAt
    ) {}

    @Builder
    public record SupportTicketDto(
            UUID id,
            String ticketNumber,
            UUID customerId,
            String customerName,
            String customerPhone,
            String category,
            String priority,
            String status,
            String subject,
            String description,
            UUID assignedStaffId,
            String assignedStaffName,
            String slaDueAt,
            Integer satisfactionRating,
            String createdAt,
            String updatedAt,
            List<TicketMessageDto> messages
    ) {}

    @Builder
    public record SupportFaqDto(
            UUID id,
            String category,
            String question,
            String answer,
            int displayOrder,
            boolean active
    ) {}

    @Builder
    public record CreateFaqRequest(
            String category,
            String question,
            String answer,
            int displayOrder
    ) {}

    @Builder
    public record PrivacyDataRequestDto(
            UUID id,
            UUID customerId,
            String requestType,
            String status,
            String reason,
            String requestedAt,
            String processedAt
    ) {}

    @Builder
    public record CreatePrivacyRequest(
            UUID customerId,
            String requestType, // EXPORT_DATA, DELETE_ACCOUNT
            String reason
    ) {}

    @Builder
    public record TenantHealthDto(
            UUID tenantId,
            String tenantName,
            String tenantCode,
            String status,
            long customerCount,
            long activeEnrolmentCount,
            long invoiceCount,
            long openTicketCount,
            double slaCompliancePct,
            int enabledFeaturesCount,
            String planTier,
            long productLimitQuota,
            long currentProductCount
    ) {}
}

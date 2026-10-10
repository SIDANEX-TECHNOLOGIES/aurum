package com.aurum.inventory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class InventoryDtos {

    @Builder
    public record CreateStockItemRequest(
            UUID branchId,
            UUID productId,
            @NotBlank String tagNo,
            String rfidEpc,
            String huid,
            @NotBlank String metal,
            @NotBlank String purity,
            @NotNull BigDecimal grossWeightGrams,
            BigDecimal stoneWeightGrams,
            @NotNull BigDecimal netWeightGrams,
            Long stonePricePaise,
            String makingChargeType,
            BigDecimal makingChargeValue,
            Long costPricePaise,
            String locationCounter
    ) {}

    @Builder
    public record StockItemDto(
            UUID id,
            UUID branchId,
            UUID productId,
            String productName,
            String tagNo,
            String rfidEpc,
            String huid,
            String metal,
            String purity,
            BigDecimal grossWeightGrams,
            BigDecimal stoneWeightGrams,
            BigDecimal netWeightGrams,
            Long stonePricePaise,
            String makingChargeType,
            BigDecimal makingChargeValue,
            Long costPricePaise,
            String locationCounter,
            String status,
            OffsetDateTime createdAt
    ) {}

    @Builder
    public record StockMovementDto(
            UUID id,
            UUID stockItemId,
            String movementType,
            BigDecimal netWeightGrams,
            Integer quantity,
            String referenceType,
            UUID referenceId,
            String remarks,
            OffsetDateTime createdAt
    ) {}

    @Builder
    public record CreateGiftItemRequest(
            @NotBlank String giftCode,
            @NotBlank String name,
            Long costPaise,
            Integer stockQuantity,
            Integer reorderLevel,
            String description
    ) {}

    @Builder
    public record GiftItemDto(
            UUID id,
            String giftCode,
            String name,
            Long costPaise,
            Integer stockQuantity,
            Integer reorderLevel,
            String description,
            Boolean active,
            Boolean isLowStock
    ) {}

    @Builder
    public record IssueGiftRequest(
            @NotNull UUID giftItemId,
            UUID customerId,
            @NotBlank String recipientName,
            String recipientPhone,
            @NotBlank String reason,
            Integer quantity,
            String notes
    ) {}

    @Builder
    public record GiftIssueDto(
            UUID id,
            UUID giftItemId,
            String giftName,
            String giftCode,
            String receiptNo,
            UUID customerId,
            String recipientName,
            String recipientPhone,
            String reason,
            Integer quantity,
            String notes,
            OffsetDateTime createdAt
    ) {}

    @Builder
    public record TagPrintRequest(
            List<UUID> stockItemIds,
            String labelFormat // BARBELL_50X12, BUTTERFLY_60X15, COMPACT_40X20
    ) {}
}

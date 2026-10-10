package com.aurum.order.api;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class OrderDtos {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateOrderItemRequest {
        @NotNull(message = "Product ID is required")
        private UUID productId;
        @NotNull(message = "Quantity is required")
        @Builder.Default
        private Integer quantity = 1;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateOrderRequest {
        @NotNull(message = "Customer ID is required")
        private UUID customerId;
        @NotEmpty(message = "Order must contain at least one item")
        private List<CreateOrderItemRequest> items;
        @NotNull(message = "Shipping name is required")
        private String shippingName;
        @NotNull(message = "Shipping phone is required")
        private String shippingPhone;
        @NotNull(message = "Shipping address is required")
        private String shippingAddress;
        @NotNull(message = "Shipping pincode is required")
        private String shippingPincode;
        private UUID schemeVoucherId; // Optional matured chit voucher applied
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemDto {
        private UUID id;
        private UUID productId;
        private String productName;
        private String sku;
        private String imageUrl;
        private Integer quantity;
        private Long unitPricePaise;
        private Long metalRatePaisePerGram;
        private BigDecimal netWeightGrams;
        private Long makingChargePaise;
        private Long stonePricePaise;
        private Long gstPaise;
        private Long totalItemPaise;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderTimelineDto {
        private String status;
        private String title;
        private String description;
        private String actorType;
        private OffsetDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderDto {
        private UUID id;
        private String orderNumber;
        private UUID customerId;
        private String customerName;
        private String status;
        private String paymentStatus;
        private UUID paymentId;
        private UUID schemeVoucherId;
        private Long metalAmountPaise;
        private Long makingChargePaise;
        private Long stoneAmountPaise;
        private Long subtotalPaise;
        private Long gstPaise;
        private Long shippingPaise;
        private Long discountPaise;
        private Long totalPayablePaise;
        private String shippingName;
        private String shippingPhone;
        private String shippingAddress;
        private String shippingPincode;
        private String awbNumber;
        private String courierPartner;
        private String cancellationReason;
        private OffsetDateTime createdAt;
        private List<OrderItemDto> items;
        private List<OrderTimelineDto> timeline;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateOrderStatusRequest {
        @NotNull(message = "Status is required")
        private String status;
        private String remarks;
        private String cancellationReason;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TrackingResponse {
        private String orderNumber;
        private String currentStatus;
        private String awbNumber;
        private String courierPartner;
        private List<OrderTimelineDto> timeline;
        private List<String> checkpoints;
    }
}

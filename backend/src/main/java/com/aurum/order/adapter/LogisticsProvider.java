package com.aurum.order.adapter;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface LogisticsProvider {

    ShipmentResult createShipment(UUID tenantId, ShipmentRequest request);

    TrackingResult trackShipment(UUID tenantId, String awbNumber);

    String getProviderName();

    @Getter
    @Builder
    class ShipmentRequest {
        private String orderNumber;
        private String customerName;
        private String customerPhone;
        private String deliveryAddress;
        private String pincode;
        private long declaredValuePaise;
        private double weightKgs;
    }

    @Getter
    @Builder
    class ShipmentResult {
        private String awbNumber;
        private String courierPartner;
        private String status;
        private int estimatedDays;
    }

    @Getter
    @Builder
    class TrackingResult {
        private String awbNumber;
        private String courierPartner;
        private String currentStatus; // IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED
        private List<TrackingCheckpoint> checkpoints;
    }

    @Getter
    @Builder
    class TrackingCheckpoint {
        private String location;
        private String status;
        private String remarks;
        private OffsetDateTime timestamp;
    }
}

package com.aurum.order.adapter.mock;

import com.aurum.order.adapter.LogisticsProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(name = "aurum.logistics.provider", havingValue = "mock", matchIfMissing = true)
public class MockLogisticsProvider implements LogisticsProvider {

    private final SecureRandom random = new SecureRandom();

    @Override
    public ShipmentResult createShipment(UUID tenantId, ShipmentRequest request) {
        String awb = String.format("DELH-%04d-%04d", random.nextInt(10000), random.nextInt(10000));
        log.info("[MOCK LOGISTICS] Created shipment for order {} -> AWB: {}, Pincode: {}",
                request.getOrderNumber(), awb, request.getPincode());
        return ShipmentResult.builder()
                .awbNumber(awb)
                .courierPartner("Delhivery Secure Vault Logistics")
                .status("MANIFESTED")
                .estimatedDays(3)
                .build();
    }

    @Override
    public TrackingResult trackShipment(UUID tenantId, String awbNumber) {
        log.info("[MOCK LOGISTICS] Tracking AWB {}", awbNumber);
        return TrackingResult.builder()
                .awbNumber(awbNumber)
                .courierPartner("Delhivery Secure Vault Logistics")
                .currentStatus("IN_TRANSIT")
                .checkpoints(List.of(
                        TrackingCheckpoint.builder()
                                .location("Chennai Central Hub")
                                .status("PICKED_UP")
                                .remarks("Insured precious metal shipment sealed in tamper-proof pouch")
                                .timestamp(OffsetDateTime.now().minusHours(24))
                                .build(),
                        TrackingCheckpoint.builder()
                                .location("En Route Sorting Facility")
                                .status("IN_TRANSIT")
                                .remarks("Vehicle dispatched via secure route")
                                .timestamp(OffsetDateTime.now().minusHours(6))
                                .build()
                ))
                .build();
    }

    @Override
    public String getProviderName() {
        return "MOCK";
    }
}

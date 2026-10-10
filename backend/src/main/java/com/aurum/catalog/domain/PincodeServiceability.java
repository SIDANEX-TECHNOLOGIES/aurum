package com.aurum.catalog.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "pincode_serviceability")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PincodeServiceability {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "pincode", nullable = false, length = 10)
    private String pincode;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "state", nullable = false, length = 100)
    private String state;

    @Column(name = "is_serviceable", nullable = false)
    @Builder.Default
    private Boolean isServiceable = true;

    @Column(name = "cod_allowed", nullable = false)
    @Builder.Default
    private Boolean codAllowed = true;

    @Column(name = "estimated_delivery_days", nullable = false)
    @Builder.Default
    private Integer estimatedDeliveryDays = 3;

    @Column(name = "shipping_charge_paise", nullable = false)
    @Builder.Default
    private Long shippingChargePaise = 0L;
}

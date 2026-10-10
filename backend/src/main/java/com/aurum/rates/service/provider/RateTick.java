package com.aurum.rates.service.provider;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateTick {
    private String metal;
    private String purity;
    private Long buyRatePaise;
    private Long sellRatePaise;
}

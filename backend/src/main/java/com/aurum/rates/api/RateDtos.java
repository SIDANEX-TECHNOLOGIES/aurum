package com.aurum.rates.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class RateDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RateResponse {
        private UUID id;
        private String metal;
        private String purity;
        private Long buyRatePaise;
        private Long sellRatePaise;
        private String source;
        private OffsetDateTime effectiveAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateRateRequest {
        @NotBlank
        private String metal;

        @NotBlank
        private String purity;

        @NotNull
        @Min(1)
        private Long buyRatePaise;

        @NotNull
        @Min(1)
        private Long sellRatePaise;

        private OffsetDateTime effectiveAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BatchUpdateRatesRequest {
        @NotNull
        private List<UpdateRateRequest> rates;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RateHistoryPoint {
        private OffsetDateTime timestamp;
        private Long buyRatePaise;
        private Long sellRatePaise;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RateHistoryResponse {
        private String metal;
        private String purity;
        private String period; // 1D, 1W, 1M, 1Y
        private List<RateHistoryPoint> history;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateRateAlertRequest {
        @NotBlank
        private String metal;

        @NotBlank
        private String purity;

        @NotNull
        @Min(1)
        private Long targetRatePaise;

        @NotBlank
        private String direction; // ABOVE, BELOW

        private String channel; // IN_APP, SMS, WHATSAPP, PUSH
        private Boolean isRepeating;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RateAlertResponse {
        private UUID id;
        private UUID customerId;
        private String metal;
        private String purity;
        private Long targetRatePaise;
        private String direction;
        private String channel;
        private Boolean isActive;
        private Boolean isRepeating;
        private OffsetDateTime triggeredAt;
        private OffsetDateTime createdAt;
    }
}

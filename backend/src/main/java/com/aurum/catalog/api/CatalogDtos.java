package com.aurum.catalog.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public class CatalogDtos {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CategoryDto {
        private UUID id;
        private String name;
        private String slug;
        private String description;
        private String imageUrl;
        private Integer displayOrder;
        private Boolean isActive;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateCategoryRequest {
        @NotBlank(message = "Category name is required")
        private String name;
        @NotBlank(message = "Slug is required")
        private String slug;
        private String description;
        private String imageUrl;
        private Integer displayOrder;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PriceBreakdownDto {
        private Long metalRatePaisePerGram;
        private BigDecimal netWeightGrams;
        private Long metalAmountPaise;
        private String makingChargeType;
        private BigDecimal makingChargeValue;
        private Long makingChargePaise;
        private Long stoneAmountPaise;
        private Long subtotalPaise;
        private Double gstPercentage;
        private Long gstPaise;
        private Long totalPayablePaise;
        private String formattedSummary;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TryonAssetDto {
        private UUID id;
        private String anchorType;
        private String assetUrl;
        private BigDecimal scaleFactor;
        private BigDecimal offsetX;
        private BigDecimal offsetY;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductDto {
        private UUID id;
        private UUID categoryId;
        private String categoryName;
        private String name;
        private String slug;
        private String sku;
        private String description;
        private String metal;
        private String purity;
        private BigDecimal grossWeightGrams;
        private BigDecimal netWeightGrams;
        private BigDecimal stoneWeightGrams;
        private Long stonePricePaise;
        private String makingChargeType;
        private BigDecimal makingChargeValue;
        private String huidHallmarkNo;
        private Integer stockQuantity;
        private Boolean isFeatured;
        private Boolean isActive;
        private List<String> tags;
        private List<String> mediaUrls;
        private List<TryonAssetDto> tryonAssets;
        private PriceBreakdownDto priceBreakdown;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateProductRequest {
        private UUID categoryId;
        @NotBlank(message = "Product name is required")
        private String name;
        @NotBlank(message = "Slug is required")
        private String slug;
        @NotBlank(message = "SKU is required")
        private String sku;
        private String description;
        @NotBlank(message = "Metal is required")
        private String metal;
        @NotBlank(message = "Purity is required")
        private String purity;
        @NotNull(message = "Gross weight is required")
        private BigDecimal grossWeightGrams;
        @NotNull(message = "Net weight is required")
        private BigDecimal netWeightGrams;
        private BigDecimal stoneWeightGrams;
        private Long stonePricePaise;
        private String makingChargeType;
        private BigDecimal makingChargeValue;
        private String huidHallmarkNo;
        private Integer stockQuantity;
        private Boolean isFeatured;
        private List<String> tags;
        private List<String> mediaUrls;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PincodeCheckResponse {
        private String pincode;
        private String city;
        private String state;
        private Boolean isServiceable;
        private Boolean codAllowed;
        private Integer estimatedDays;
        private Long shippingChargePaise;
    }
}

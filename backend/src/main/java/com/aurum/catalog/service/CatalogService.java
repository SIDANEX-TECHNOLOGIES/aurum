package com.aurum.catalog.service;

import com.aurum.catalog.api.CatalogDtos.*;
import com.aurum.catalog.domain.*;
import com.aurum.catalog.repo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductMediaRepository mediaRepository;
    private final ProductTryonAssetRepository tryonRepository;
    private final PincodeServiceabilityRepository pincodeRepository;
    private final PricingService pricingService;

    public static final int DEFAULT_PRODUCT_LIMIT = 200;

    // --- Category Management ---

    @Transactional(readOnly = true)
    public List<CategoryDto> getCategories(UUID tenantId) {
        return categoryRepository.findByTenantIdAndIsActiveTrueOrderByDisplayOrderAsc(tenantId).stream()
                .map(this::toCategoryDto)
                .toList();
    }

    @Transactional
    public CategoryDto createCategory(UUID tenantId, CreateCategoryRequest req) {
        Category cat = Category.builder()
                .tenantId(tenantId)
                .name(req.getName().trim())
                .slug(req.getSlug().trim().toLowerCase())
                .description(req.getDescription())
                .imageUrl(req.getImageUrl())
                .displayOrder(req.getDisplayOrder() != null ? req.getDisplayOrder() : 1)
                .isActive(true)
                .build();
        return toCategoryDto(categoryRepository.save(cat));
    }

    // --- Product Management ---

    @Transactional(readOnly = true)
    public Page<ProductDto> searchProducts(UUID tenantId, UUID categoryId, String metal, String purity,
                                           Boolean featured, String query, Pageable pageable) {
        return productRepository.searchProducts(tenantId, categoryId, metal, purity, featured, query, pageable)
                .map(p -> toProductDto(tenantId, p));
    }

    @Transactional(readOnly = true)
    public ProductDto getProductById(UUID tenantId, UUID productId) {
        Product product = productRepository.findByTenantIdAndId(tenantId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + productId));
        return toProductDto(tenantId, product);
    }

    @Transactional(readOnly = true)
    public ProductDto getProductBySlug(UUID tenantId, String slug) {
        Product product = productRepository.findByTenantIdAndSlug(tenantId, slug.trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found for slug: " + slug));
        return toProductDto(tenantId, product);
    }

    @Transactional
    public ProductDto createProduct(UUID tenantId, CreateProductRequest req) {
        // Enforce PRODUCT_LIMIT rule
        long currentCount = productRepository.countByTenantId(tenantId);
        if (currentCount >= DEFAULT_PRODUCT_LIMIT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    String.format("Product limit reached: Store plan allows up to %d active catalog products", DEFAULT_PRODUCT_LIMIT));
        }

        Category category = null;
        if (req.getCategoryId() != null) {
            category = categoryRepository.findByTenantIdAndId(tenantId, req.getCategoryId()).orElse(null);
        }

        Product product = Product.builder()
                .tenantId(tenantId)
                .category(category)
                .name(req.getName().trim())
                .slug(req.getSlug().trim().toLowerCase())
                .sku(req.getSku().trim().toUpperCase())
                .description(req.getDescription())
                .metal(req.getMetal().trim().toUpperCase())
                .purity(req.getPurity().trim().toUpperCase())
                .grossWeightGrams(req.getGrossWeightGrams())
                .netWeightGrams(req.getNetWeightGrams())
                .stoneWeightGrams(req.getStoneWeightGrams() != null ? req.getStoneWeightGrams() : BigDecimal.ZERO)
                .stonePricePaise(req.getStonePricePaise() != null ? req.getStonePricePaise() : 0L)
                .makingChargeType(req.getMakingChargeType() != null ? req.getMakingChargeType().toUpperCase() : "PERCENTAGE")
                .makingChargeValue(req.getMakingChargeValue() != null ? req.getMakingChargeValue() : BigDecimal.valueOf(12.0))
                .huidHallmarkNo(req.getHuidHallmarkNo())
                .stockQuantity(req.getStockQuantity() != null ? req.getStockQuantity() : 1)
                .isFeatured(Boolean.TRUE.equals(req.getIsFeatured()))
                .isActive(true)
                .build();

        Product saved = productRepository.save(product);

        // Attach media if provided
        if (req.getMediaUrls() != null && !req.getMediaUrls().isEmpty()) {
            int order = 1;
            for (String url : req.getMediaUrls()) {
                mediaRepository.save(ProductMedia.builder()
                        .tenantId(tenantId)
                        .productId(saved.getId())
                        .mediaUrl(url.trim())
                        .isPrimary(order == 1)
                        .displayOrder(order++)
                        .build());
            }
        }

        return toProductDto(tenantId, saved);
    }

    // --- Pincode Serviceability ---

    @Transactional(readOnly = true)
    public PincodeCheckResponse checkPincode(UUID tenantId, String pincode) {
        return pincodeRepository.findByTenantIdAndPincode(tenantId, pincode.trim())
                .map(p -> PincodeCheckResponse.builder()
                        .pincode(p.getPincode())
                        .city(p.getCity())
                        .state(p.getState())
                        .isServiceable(p.getIsServiceable())
                        .codAllowed(p.getCodAllowed())
                        .estimatedDays(p.getEstimatedDeliveryDays())
                        .shippingChargePaise(p.getShippingChargePaise())
                        .build())
                .orElseGet(() -> PincodeCheckResponse.builder()
                        .pincode(pincode)
                        .city("Unknown")
                        .state("Unknown")
                        .isServiceable(false)
                        .codAllowed(false)
                        .estimatedDays(0)
                        .shippingChargePaise(0L)
                        .build());
    }

    public ProductDto toProductDto(UUID tenantId, Product p) {
        List<String> mediaUrls = mediaRepository.findByTenantIdAndProductIdOrderByDisplayOrderAsc(tenantId, p.getId()).stream()
                .map(ProductMedia::getMediaUrl)
                .toList();

        List<TryonAssetDto> tryonAssets = tryonRepository.findByTenantIdAndProductId(tenantId, p.getId()).stream()
                .map(t -> TryonAssetDto.builder()
                        .id(t.getId())
                        .anchorType(t.getAnchorType())
                        .assetUrl(t.getAssetUrl())
                        .scaleFactor(t.getScaleFactor())
                        .offsetX(t.getOffsetX())
                        .offsetY(t.getOffsetY())
                        .build())
                .toList();

        PriceBreakdownDto price = pricingService.calculatePrice(tenantId, p);

        return ProductDto.builder()
                .id(p.getId())
                .categoryId(p.getCategory() != null ? p.getCategory().getId() : null)
                .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
                .name(p.getName())
                .slug(p.getSlug())
                .sku(p.getSku())
                .description(p.getDescription())
                .metal(p.getMetal())
                .purity(p.getPurity())
                .grossWeightGrams(p.getGrossWeightGrams())
                .netWeightGrams(p.getNetWeightGrams())
                .stoneWeightGrams(p.getStoneWeightGrams())
                .stonePricePaise(p.getStonePricePaise())
                .makingChargeType(p.getMakingChargeType())
                .makingChargeValue(p.getMakingChargeValue())
                .huidHallmarkNo(p.getHuidHallmarkNo())
                .stockQuantity(p.getStockQuantity())
                .isFeatured(p.getIsFeatured())
                .isActive(p.getIsActive())
                .mediaUrls(mediaUrls)
                .tryonAssets(tryonAssets)
                .priceBreakdown(price)
                .build();
    }

    public CategoryDto toCategoryDto(Category c) {
        return CategoryDto.builder()
                .id(c.getId())
                .name(c.getName())
                .slug(c.getSlug())
                .description(c.getDescription())
                .imageUrl(c.getImageUrl())
                .displayOrder(c.getDisplayOrder())
                .isActive(c.getIsActive())
                .build();
    }
}

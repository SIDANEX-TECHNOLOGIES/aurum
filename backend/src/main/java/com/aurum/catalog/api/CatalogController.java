package com.aurum.catalog.api;

import com.aurum.catalog.api.CatalogDtos.*;
import com.aurum.catalog.service.CatalogService;
import com.aurum.common.context.TenantContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    // --- Categories ---
    @GetMapping("/categories")
    public ResponseEntity<List<CategoryDto>> getCategories() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(catalogService.getCategories(tenantId));
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryDto> createCategory(@Valid @RequestBody CreateCategoryRequest req) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(catalogService.createCategory(tenantId, req));
    }

    // --- Products ---
    @GetMapping("/products")
    public ResponseEntity<Page<ProductDto>> getProducts(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String metal,
            @RequestParam(required = false) String purity,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(catalogService.searchProducts(tenantId, categoryId, metal, purity, featured, query, PageRequest.of(page, size)));
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ProductDto> getProductById(@PathVariable UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(catalogService.getProductById(tenantId, id));
    }

    @GetMapping("/products/slug/{slug}")
    public ResponseEntity<ProductDto> getProductBySlug(@PathVariable String slug) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(catalogService.getProductBySlug(tenantId, slug));
    }

    @PostMapping("/products")
    public ResponseEntity<ProductDto> createProduct(@Valid @RequestBody CreateProductRequest req) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(catalogService.createProduct(tenantId, req));
    }

    // --- Pincode Serviceability ---
    @GetMapping("/pincodes/{pincode}")
    public ResponseEntity<PincodeCheckResponse> checkPincode(@PathVariable String pincode) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(catalogService.checkPincode(tenantId, pincode));
    }
}

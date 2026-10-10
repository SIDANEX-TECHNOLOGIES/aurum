package com.aurum.catalog.repo;

import com.aurum.catalog.domain.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {
    Optional<Product> findByTenantIdAndId(UUID tenantId, UUID id);
    Optional<Product> findByTenantIdAndSlug(UUID tenantId, String slug);
    Optional<Product> findByTenantIdAndSku(UUID tenantId, String sku);
    long countByTenantId(UUID tenantId);

    @Query("SELECT p FROM Product p WHERE p.tenantId = :tenantId AND p.isActive = true " +
           "AND (:categoryId IS NULL OR p.category.id = :categoryId) " +
           "AND (:metal IS NULL OR p.metal = :metal) " +
           "AND (:purity IS NULL OR p.purity = :purity) " +
           "AND (:featured IS NULL OR p.isFeatured = :featured) " +
           "AND (:query IS NULL OR :query = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Product> searchProducts(
            @Param("tenantId") UUID tenantId,
            @Param("categoryId") UUID categoryId,
            @Param("metal") String metal,
            @Param("purity") String purity,
            @Param("featured") Boolean featured,
            @Param("query") String query,
            Pageable pageable
    );

    List<Product> findByTenantIdAndIsFeaturedTrueAndIsActiveTrue(UUID tenantId);
}

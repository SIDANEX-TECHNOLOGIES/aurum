package com.aurum.catalog.repo;

import com.aurum.catalog.domain.ProductTryonAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductTryonAssetRepository extends JpaRepository<ProductTryonAsset, UUID> {
    List<ProductTryonAsset> findByTenantIdAndProductId(UUID tenantId, UUID productId);
    Optional<ProductTryonAsset> findByTenantIdAndProductIdAndAnchorType(UUID tenantId, UUID productId, String anchorType);
}

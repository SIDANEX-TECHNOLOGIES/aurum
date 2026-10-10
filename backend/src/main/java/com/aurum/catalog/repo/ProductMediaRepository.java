package com.aurum.catalog.repo;

import com.aurum.catalog.domain.ProductMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProductMediaRepository extends JpaRepository<ProductMedia, UUID> {
    List<ProductMedia> findByTenantIdAndProductIdOrderByDisplayOrderAsc(UUID tenantId, UUID productId);
}

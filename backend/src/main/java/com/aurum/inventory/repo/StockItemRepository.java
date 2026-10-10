package com.aurum.inventory.repo;

import com.aurum.inventory.domain.StockItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StockItemRepository extends JpaRepository<StockItem, UUID> {

    Optional<StockItem> findByTenantIdAndTagNo(UUID tenantId, String tagNo);

    Optional<StockItem> findByTenantIdAndHuid(UUID tenantId, String huid);

    List<StockItem> findByTenantId(UUID tenantId);

    Page<StockItem> findByTenantId(UUID tenantId, Pageable pageable);

    Page<StockItem> findByTenantIdAndStatus(UUID tenantId, String status, Pageable pageable);

    List<StockItem> findByTenantIdAndStatus(UUID tenantId, String status);

    long countByTenantIdAndStatus(UUID tenantId, String status);

    boolean existsByTenantIdAndTagNo(UUID tenantId, String tagNo);
}

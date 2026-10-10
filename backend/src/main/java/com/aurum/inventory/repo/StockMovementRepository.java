package com.aurum.inventory.repo;

import com.aurum.inventory.domain.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    List<StockMovement> findByTenantIdAndStockItemIdOrderByCreatedAtDesc(UUID tenantId, UUID stockItemId);

    Page<StockMovement> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);
}

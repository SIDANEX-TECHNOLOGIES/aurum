package com.aurum.inventory.repo;

import com.aurum.inventory.domain.GiftItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GiftItemRepository extends JpaRepository<GiftItem, UUID> {

    List<GiftItem> findByTenantIdAndActiveTrue(UUID tenantId);

    Optional<GiftItem> findByTenantIdAndGiftCode(UUID tenantId, String giftCode);

    boolean existsByTenantIdAndGiftCode(UUID tenantId, String giftCode);
}

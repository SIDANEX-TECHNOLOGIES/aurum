package com.aurum.digigold.repo;

import com.aurum.digigold.domain.DigiGoldSellPayout;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DigiGoldSellPayoutRepository extends JpaRepository<DigiGoldSellPayout, UUID> {

    List<DigiGoldSellPayout> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    Page<DigiGoldSellPayout> findByTenantIdAndStatusOrderByCreatedAtDesc(UUID tenantId, String status, Pageable pageable);

    Page<DigiGoldSellPayout> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);
}

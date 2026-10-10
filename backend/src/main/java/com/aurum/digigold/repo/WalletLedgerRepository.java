package com.aurum.digigold.repo;

import com.aurum.digigold.domain.WalletLedger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WalletLedgerRepository extends JpaRepository<WalletLedger, UUID> {

    List<WalletLedger> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    Page<WalletLedger> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId, Pageable pageable);

    List<WalletLedger> findByTenantIdAndWalletIdOrderByCreatedAtDesc(UUID tenantId, UUID walletId);
}

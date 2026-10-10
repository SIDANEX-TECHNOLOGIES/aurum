package com.aurum.digigold.repo;

import com.aurum.digigold.domain.CustomerMetalWallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerMetalWalletRepository extends JpaRepository<CustomerMetalWallet, UUID> {

    Optional<CustomerMetalWallet> findByTenantIdAndCustomerId(UUID tenantId, UUID customerId);
}

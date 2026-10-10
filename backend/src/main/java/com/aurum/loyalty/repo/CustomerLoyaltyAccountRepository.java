package com.aurum.loyalty.repo;

import com.aurum.loyalty.domain.CustomerLoyaltyAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerLoyaltyAccountRepository extends JpaRepository<CustomerLoyaltyAccount, UUID> {
    Optional<CustomerLoyaltyAccount> findByTenantIdAndCustomerId(UUID tenantId, UUID customerId);
}

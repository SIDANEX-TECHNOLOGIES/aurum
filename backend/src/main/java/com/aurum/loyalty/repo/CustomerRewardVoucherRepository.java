package com.aurum.loyalty.repo;

import com.aurum.loyalty.domain.CustomerRewardVoucher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRewardVoucherRepository extends JpaRepository<CustomerRewardVoucher, UUID> {
    List<CustomerRewardVoucher> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);
    List<CustomerRewardVoucher> findByTenantIdAndCustomerIdAndStatusOrderByCreatedAtDesc(UUID tenantId, UUID customerId, String status);
    Optional<CustomerRewardVoucher> findByTenantIdAndVoucherCode(UUID tenantId, String voucherCode);
    Optional<CustomerRewardVoucher> findByTenantIdAndId(UUID tenantId, UUID id);
}

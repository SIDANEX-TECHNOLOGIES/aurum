package com.aurum.customer.repo;

import com.aurum.customer.domain.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByTenantIdAndPhone(UUID tenantId, String phone);

    Optional<Customer> findByTenantIdAndCustomerCode(UUID tenantId, String customerCode);

    Optional<Customer> findByTenantIdAndReferralCode(UUID tenantId, String referralCode);

    Optional<Customer> findByTenantIdAndId(UUID tenantId, UUID id);

    long countByTenantId(UUID tenantId);

    java.util.List<Customer> findByTenantId(UUID tenantId);

    @Query("SELECT c FROM Customer c WHERE c.tenantId = :tenantId AND " +
           "(:status IS NULL OR c.status = :status) AND " +
           "(:branchId IS NULL OR c.branchId = :branchId) AND " +
           "(:query IS NULL OR :query = '' OR " +
           "LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "c.phone LIKE CONCAT('%', :query, '%') OR " +
           "LOWER(c.customerCode) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Customer> searchCustomers(
            @Param("tenantId") UUID tenantId,
            @Param("query") String query,
            @Param("status") String status,
            @Param("branchId") UUID branchId,
            Pageable pageable);
}

package com.aurum.inventory.repo;

import com.aurum.inventory.domain.GiftIssue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GiftIssueRepository extends JpaRepository<GiftIssue, UUID> {

    Page<GiftIssue> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    List<GiftIssue> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    Optional<GiftIssue> findByTenantIdAndReceiptNo(UUID tenantId, String receiptNo);
}

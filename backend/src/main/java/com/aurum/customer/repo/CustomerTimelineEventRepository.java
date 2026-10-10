package com.aurum.customer.repo;

import com.aurum.customer.domain.CustomerTimelineEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CustomerTimelineEventRepository extends JpaRepository<CustomerTimelineEvent, UUID> {

    List<CustomerTimelineEvent> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    Page<CustomerTimelineEvent> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId, Pageable pageable);
}

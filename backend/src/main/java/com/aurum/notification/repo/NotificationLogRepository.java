package com.aurum.notification.repo;

import com.aurum.notification.domain.NotificationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {

    Page<NotificationLog> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Page<NotificationLog> findByTenantIdAndChannelOrderByCreatedAtDesc(UUID tenantId, String channel, Pageable pageable);

    List<NotificationLog> findByTenantIdAndCustomerIdAndChannelOrderByCreatedAtDesc(
            UUID tenantId, UUID customerId, String channel
    );

    long countByTenantIdAndCustomerIdAndChannelAndReadAtIsNull(
            UUID tenantId, UUID customerId, String channel
    );
}

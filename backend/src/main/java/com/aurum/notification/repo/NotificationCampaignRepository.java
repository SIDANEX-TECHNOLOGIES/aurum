package com.aurum.notification.repo;

import com.aurum.notification.domain.NotificationCampaign;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationCampaignRepository extends JpaRepository<NotificationCampaign, UUID> {

    Page<NotificationCampaign> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Page<NotificationCampaign> findByTenantIdAndStatusOrderByCreatedAtDesc(UUID tenantId, String status, Pageable pageable);

    List<NotificationCampaign> findByStatusAndScheduledAtLessThanEqual(String status, java.time.OffsetDateTime scheduledAt);

    Optional<NotificationCampaign> findByTenantIdAndId(UUID tenantId, UUID id);
}

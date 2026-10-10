package com.aurum.notification.repo;

import com.aurum.notification.domain.NotificationTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, UUID> {

    List<NotificationTemplate> findByTenantIdOrderByTemplateCodeAscLanguageAsc(UUID tenantId);

    Optional<NotificationTemplate> findByTenantIdAndTemplateCodeAndChannelAndLanguage(
            UUID tenantId, String templateCode, String channel, String language
    );

    Optional<NotificationTemplate> findFirstByTenantIdAndTemplateCodeAndChannel(
            UUID tenantId, String templateCode, String channel
    );
}

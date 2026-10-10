package com.aurum.notification.repo;

import com.aurum.notification.domain.CustomerNotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerNotificationPreferenceRepository extends JpaRepository<CustomerNotificationPreference, UUID> {

    Optional<CustomerNotificationPreference> findByTenantIdAndCustomerId(UUID tenantId, UUID customerId);
}

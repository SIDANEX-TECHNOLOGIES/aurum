package com.aurum.auth.repo;

import com.aurum.auth.domain.DeviceRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeviceRegistrationRepository extends JpaRepository<DeviceRegistration, UUID> {
    Optional<DeviceRegistration> findByTenantIdAndUserIdAndDeviceId(UUID tenantId, UUID userId, String deviceId);
}

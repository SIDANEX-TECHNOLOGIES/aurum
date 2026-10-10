package com.aurum.support.repo;

import com.aurum.support.domain.SupportFaq;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupportFaqRepository extends JpaRepository<SupportFaq, UUID> {
    List<SupportFaq> findByTenantIdAndActiveTrueOrderByDisplayOrderAsc(UUID tenantId);
    List<SupportFaq> findByTenantIdOrderByDisplayOrderAsc(UUID tenantId);
    Optional<SupportFaq> findByTenantIdAndId(UUID tenantId, UUID id);
}

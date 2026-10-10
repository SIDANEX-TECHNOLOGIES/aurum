package com.aurum.insights.repo;

import com.aurum.insights.domain.SavedInsight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SavedInsightRepository extends JpaRepository<SavedInsight, UUID> {
    List<SavedInsight> findByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    List<SavedInsight> findByTenantIdAndStatusOrderByCreatedAtDesc(UUID tenantId, String status);
}

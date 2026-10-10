package com.aurum.catalog.repo;

import com.aurum.catalog.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findByTenantIdAndIsActiveTrueOrderByDisplayOrderAsc(UUID tenantId);
    List<Category> findByTenantIdOrderByDisplayOrderAsc(UUID tenantId);
    Optional<Category> findByTenantIdAndSlug(UUID tenantId, String slug);
    Optional<Category> findByTenantIdAndId(UUID tenantId, UUID id);
}

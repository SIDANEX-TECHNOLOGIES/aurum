package com.aurum.rates.repo;

import com.aurum.rates.domain.MetalRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MetalRateRepository extends JpaRepository<MetalRate, UUID> {

    @Query(value = """
        SELECT * FROM metal_rates
        WHERE tenant_id = :tenantId
          AND metal = :metal
          AND purity = :purity
        ORDER BY effective_at DESC
        LIMIT 1
    """, nativeQuery = true)
    Optional<MetalRate> findLatestByTenantAndMetalAndPurity(
            @Param("tenantId") UUID tenantId,
            @Param("metal") String metal,
            @Param("purity") String purity
    );

    @Query(value = """
        SELECT DISTINCT ON (metal, purity) *
        FROM metal_rates
        WHERE tenant_id = :tenantId
        ORDER BY metal, purity, effective_at DESC
    """, nativeQuery = true)
    List<MetalRate> findCurrentRatesForTenant(@Param("tenantId") UUID tenantId);

    List<MetalRate> findByTenantIdAndEffectiveAtAfterOrderByEffectiveAtAsc(UUID tenantId, OffsetDateTime since);

    List<MetalRate> findTop50ByTenantIdOrderByEffectiveAtDesc(UUID tenantId);
}

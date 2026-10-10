package com.aurum.digigold.repo;

import com.aurum.digigold.domain.DigiGoldSip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface DigiGoldSipRepository extends JpaRepository<DigiGoldSip, UUID> {

    List<DigiGoldSip> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    List<DigiGoldSip> findByTenantIdAndStatusAndNextRunDateLessThanEqual(UUID tenantId, String status, LocalDate date);
}

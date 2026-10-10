package com.aurum.scheme.repo;

import com.aurum.scheme.domain.SchemeEnrolment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SchemeEnrolmentRepository extends JpaRepository<SchemeEnrolment, UUID> {

    Optional<SchemeEnrolment> findByTenantIdAndEnrolmentNumber(UUID tenantId, String enrolmentNumber);

    List<SchemeEnrolment> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    List<SchemeEnrolment> findByTenantId(UUID tenantId);

    Page<SchemeEnrolment> findByTenantId(UUID tenantId, Pageable pageable);

    Page<SchemeEnrolment> findByTenantIdAndStatus(UUID tenantId, String status, Pageable pageable);

    long countByTenantId(UUID tenantId);

    long countByTenantIdAndCustomerId(UUID tenantId, UUID customerId);

    @Query("SELECT e FROM SchemeEnrolment e WHERE e.tenantId = :tenantId AND e.status = 'ACTIVE' AND e.maturityDate <= :today")
    List<SchemeEnrolment> findMaturedEnrolments(@Param("tenantId") UUID tenantId, @Param("today") LocalDate today);
}

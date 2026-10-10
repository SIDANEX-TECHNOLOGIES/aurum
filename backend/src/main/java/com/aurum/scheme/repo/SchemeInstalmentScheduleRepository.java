package com.aurum.scheme.repo;

import com.aurum.scheme.domain.SchemeInstalmentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SchemeInstalmentScheduleRepository extends JpaRepository<SchemeInstalmentSchedule, UUID> {

    List<SchemeInstalmentSchedule> findByTenantIdAndEnrolmentIdOrderByInstalmentNumberAsc(UUID tenantId, UUID enrolmentId);

    Optional<SchemeInstalmentSchedule> findByTenantIdAndEnrolmentIdAndInstalmentNumber(UUID tenantId, UUID enrolmentId, Integer instalmentNumber);

    @Query("SELECT s FROM SchemeInstalmentSchedule s WHERE s.tenantId = :tenantId AND s.status = 'PENDING' AND s.gracePeriodEndDate < :today")
    List<SchemeInstalmentSchedule> findOverdueSchedules(@Param("tenantId") UUID tenantId, @Param("today") LocalDate today);

    @Query("SELECT s FROM SchemeInstalmentSchedule s WHERE s.tenantId = :tenantId AND s.status = 'PENDING' AND s.dueDate BETWEEN :startDate AND :endDate")
    List<SchemeInstalmentSchedule> findPendingDueBetween(@Param("tenantId") UUID tenantId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}

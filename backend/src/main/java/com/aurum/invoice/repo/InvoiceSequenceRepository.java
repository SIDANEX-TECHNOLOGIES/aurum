package com.aurum.invoice.repo;

import com.aurum.invoice.domain.InvoiceSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceSequenceRepository extends JpaRepository<InvoiceSequence, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM InvoiceSequence s WHERE s.tenantId = :tenantId AND s.branchId = :branchId AND s.financialYear = :financialYear AND s.sequenceType = :sequenceType")
    Optional<InvoiceSequence> findByScopeWithLock(
            @Param("tenantId") UUID tenantId,
            @Param("branchId") UUID branchId,
            @Param("financialYear") String financialYear,
            @Param("sequenceType") String sequenceType
    );

    Optional<InvoiceSequence> findByTenantIdAndBranchIdAndFinancialYearAndSequenceType(
            UUID tenantId,
            UUID branchId,
            String financialYear,
            String sequenceType
    );
}

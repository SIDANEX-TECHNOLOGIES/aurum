package com.aurum.scheme.repo;

import com.aurum.scheme.domain.SchemeLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SchemeLedgerEntryRepository extends JpaRepository<SchemeLedgerEntry, UUID> {

    List<SchemeLedgerEntry> findByTenantIdAndEnrolmentIdOrderByEntryNumberAsc(UUID tenantId, UUID enrolmentId);

    @Query("SELECT COALESCE(MAX(e.entryNumber), 0) FROM SchemeLedgerEntry e WHERE e.tenantId = :tenantId AND e.enrolmentId = :enrolmentId")
    long findMaxEntryNumber(@Param("tenantId") UUID tenantId, @Param("enrolmentId") UUID enrolmentId);

    @Query("SELECT e FROM SchemeLedgerEntry e WHERE e.tenantId = :tenantId AND e.enrolmentId = :enrolmentId ORDER BY e.entryNumber DESC LIMIT 1")
    Optional<SchemeLedgerEntry> findLatestEntry(@Param("tenantId") UUID tenantId, @Param("enrolmentId") UUID enrolmentId);
}

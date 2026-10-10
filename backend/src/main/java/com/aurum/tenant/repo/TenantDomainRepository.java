package com.aurum.tenant.repo;

import com.aurum.tenant.domain.TenantDomain;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantDomainRepository extends JpaRepository<TenantDomain, UUID> {
    Optional<TenantDomain> findByDomain(String domain);
}

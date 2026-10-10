package com.aurum.scheme.repo;

import com.aurum.scheme.domain.RedemptionVoucher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RedemptionVoucherRepository extends JpaRepository<RedemptionVoucher, UUID> {

    Optional<RedemptionVoucher> findByTenantIdAndVoucherCode(UUID tenantId, String voucherCode);

    Optional<RedemptionVoucher> findByTenantIdAndQrVerificationToken(UUID tenantId, String qrVerificationToken);

    List<RedemptionVoucher> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    Page<RedemptionVoucher> findByTenantIdAndStatus(UUID tenantId, String status, Pageable pageable);

    Page<RedemptionVoucher> findByTenantId(UUID tenantId, Pageable pageable);

    List<RedemptionVoucher> findByTenantIdAndEnrolmentId(UUID tenantId, UUID enrolmentId);
}

package com.aurum.payment.repo;

import com.aurum.payment.domain.PaymentReconciliationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PaymentReconciliationLogRepository extends JpaRepository<PaymentReconciliationLog, UUID> {

    List<PaymentReconciliationLog> findByTenantIdAndTransactionIdOrderByCreatedAtDesc(UUID tenantId, UUID transactionId);
}

package com.aurum.payment.repo;

import com.aurum.payment.domain.PaymentTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {

    Optional<PaymentTransaction> findByTenantIdAndOrderId(UUID tenantId, String orderId);

    Optional<PaymentTransaction> findByTenantIdAndReceiptNumber(UUID tenantId, String receiptNumber);

    Optional<PaymentTransaction> findByTenantIdAndGatewayOrderId(UUID tenantId, String gatewayOrderId);

    Optional<PaymentTransaction> findByTenantIdAndIdempotencyKey(UUID tenantId, String idempotencyKey);

    Optional<PaymentTransaction> findByGatewayAndGatewayPaymentId(String gateway, String gatewayPaymentId);

    Page<PaymentTransaction> findByTenantId(UUID tenantId, Pageable pageable);

    Page<PaymentTransaction> findByTenantIdAndStatus(UUID tenantId, String status, Pageable pageable);

    List<PaymentTransaction> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);

    List<PaymentTransaction> findByTenantIdAndEnrolmentIdOrderByCreatedAtDesc(UUID tenantId, UUID enrolmentId);

    @Query("SELECT pt FROM PaymentTransaction pt WHERE pt.status = 'PENDING' AND pt.createdAt <= :olderThan")
    List<PaymentTransaction> findPendingTransactionsOlderThan(@Param("olderThan") OffsetDateTime olderThan);

    long countByTenantId(UUID tenantId);
}

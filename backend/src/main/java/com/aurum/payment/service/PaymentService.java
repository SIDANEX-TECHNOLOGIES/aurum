package com.aurum.payment.service;

import com.aurum.audit.service.AuditService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.payment.api.PaymentDtos.*;
import com.aurum.payment.domain.PaymentReconciliationLog;
import com.aurum.payment.domain.PaymentTransaction;
import com.aurum.payment.repo.PaymentReconciliationLogRepository;
import com.aurum.payment.repo.PaymentTransactionRepository;
import com.aurum.payment.service.gateway.PaymentGateway;
import com.aurum.payment.service.gateway.PaymentGatewayFactory;
import com.aurum.scheme.api.SchemeDtos.RecordPaymentRequest;
import com.aurum.scheme.domain.SchemeEnrolment;
import com.aurum.scheme.domain.SchemeInstalmentSchedule;
import com.aurum.scheme.domain.SchemePlan;
import com.aurum.scheme.repo.SchemeEnrolmentRepository;
import com.aurum.scheme.repo.SchemeInstalmentScheduleRepository;
import com.aurum.scheme.repo.SchemePlanRepository;
import com.aurum.scheme.service.SchemeService;
import com.aurum.tenant.api.TenantConfigDto;
import com.aurum.tenant.service.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentTransactionRepository transactionRepository;
    private final PaymentReconciliationLogRepository reconLogRepository;
    private final PaymentGatewayFactory gatewayFactory;
    private final UpiPaymentService upiPaymentService;
    private final ReceiptPrinterService receiptPrinterService;
    private final PaymentInvoicePdfService invoicePdfService;
    private final SchemeEnrolmentRepository enrolmentRepository;
    private final SchemeInstalmentScheduleRepository scheduleRepository;
    private final SchemePlanRepository planRepository;
    private final CustomerRepository customerRepository;
    private final SchemeService schemeService;
    private final TenantService tenantService;
    private final AuditService auditService;

    private final SecureRandom secureRandom = new SecureRandom();

    // --- Order Creation ---

    @Transactional
    public PaymentOrderResponse createPaymentOrder(CreatePaymentOrderRequest req, UUID actorId, String actorType) {
        UUID tenantId = TenantContext.getTenantId();

        // Check Idempotency Key
        if (req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()) {
            Optional<PaymentTransaction> existing = transactionRepository
                    .findByTenantIdAndIdempotencyKey(tenantId, req.getIdempotencyKey());
            if (existing.isPresent()) {
                return mapToOrderResponse(existing.get());
            }
        }

        UUID customerId = req.getCustomerId();
        Integer instNum = req.getInstalmentNumber();

        // Enrolment & Schedule Verification
        if (req.getEnrolmentId() != null) {
            SchemeEnrolment enrolment = enrolmentRepository.findById(req.getEnrolmentId())
                    .filter(e -> e.getTenantId().equals(tenantId))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chit enrolment not found"));

            if (customerId == null) {
                customerId = enrolment.getCustomerId();
            }

            if (instNum == null) {
                // Find next unpaid instalment
                List<SchemeInstalmentSchedule> schedules = scheduleRepository
                        .findByTenantIdAndEnrolmentIdOrderByInstalmentNumberAsc(tenantId, enrolment.getId());
                instNum = schedules.stream()
                        .filter(s -> !"PAID".equals(s.getStatus()))
                        .map(SchemeInstalmentSchedule::getInstalmentNumber)
                        .findFirst()
                        .orElse(1);
            }
        }

        // Generate Order ID & Receipt Number
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randSuffix = String.format("%05d", secureRandom.nextInt(100000));
        String orderId = "ORD-" + dateStr + "-" + randSuffix;
        String receiptNumber = "RCP-" + dateStr + "-" + randSuffix;

        String gatewayName = (req.getGateway() != null && !req.getGateway().isBlank())
                ? req.getGateway().trim().toUpperCase() : "MOCK";

        PaymentGateway gateway = gatewayFactory.getGateway(gatewayName);
        var orderResult = gateway.createOrder(
                orderId,
                req.getAmountPaise(),
                "INR",
                receiptNumber,
                req.getCustomerNote(),
                Map.of()
        );

        PaymentTransaction tx = PaymentTransaction.builder()
                .tenantId(tenantId)
                .orderId(orderId)
                .customerId(customerId)
                .enrolmentId(req.getEnrolmentId())
                .instalmentNumber(instNum)
                .gateway(gatewayName)
                .gatewayOrderId(orderResult.getGatewayOrderId())
                .amountPaise(req.getAmountPaise())
                .currency("INR")
                .status("PENDING")
                .paymentMethod(req.getPaymentMethod() != null ? req.getPaymentMethod().toUpperCase() : "UPI")
                .receiptNumber(receiptNumber)
                .idempotencyKey(req.getIdempotencyKey())
                .metadata(orderResult.getRawResponse())
                .build();

        PaymentTransaction saved = transactionRepository.save(tx);

        // Record Reconciliation Log
        reconLogRepository.save(PaymentReconciliationLog.builder()
                .tenantId(tenantId)
                .transactionId(saved.getId())
                .action("ORDER_CREATED")
                .newStatus("PENDING")
                .actorType(actorType != null ? actorType : "SYSTEM")
                .actorId(actorId)
                .notes("Order generated via " + gatewayName + " for ₹" + (req.getAmountPaise() / 100))
                .build());

        return mapToOrderResponse(saved);
    }

    // --- Payment Verification & Completion ---

    @Transactional
    public PaymentTransactionResponse verifyAndCompletePayment(VerifyPaymentRequest req, UUID actorId, String actorType) {
        UUID tenantId = TenantContext.getTenantId();
        PaymentTransaction tx = transactionRepository.findByTenantIdAndOrderId(tenantId, req.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment transaction not found for order " + req.getOrderId()));

        // Idempotency: if already successful or reconciled, return
        if ("SUCCESS".equals(tx.getStatus()) || "RECONCILED".equals(tx.getStatus())) {
            return mapToTransactionResponse(tx);
        }

        PaymentGateway gateway = gatewayFactory.getGateway(tx.getGateway());
        var verifyResult = gateway.verifyPayment(
                tx.getOrderId(),
                req.getGatewayPaymentId(),
                req.getGatewaySignature(),
                Map.of()
        );

        if (!verifyResult.isVerified()) {
            tx.setStatus("FAILED");
            tx.setFailureReason(verifyResult.getFailureMessage());
            PaymentTransaction failed = transactionRepository.save(tx);

            reconLogRepository.save(PaymentReconciliationLog.builder()
                    .tenantId(tenantId)
                    .transactionId(tx.getId())
                    .action("STATUS_UPDATED")
                    .previousStatus("PENDING")
                    .newStatus("FAILED")
                    .actorType(actorType != null ? actorType : "SYSTEM")
                    .actorId(actorId)
                    .notes("Payment verification failed: " + verifyResult.getFailureMessage())
                    .build());

            return mapToTransactionResponse(failed);
        }

        // Verified successfully
        String previousStatus = tx.getStatus();
        tx.setStatus("SUCCESS");
        tx.setGatewayPaymentId(verifyResult.getGatewayPaymentId());
        if (req.getUpiVpa() != null) tx.setUpiVpa(req.getUpiVpa());
        if (req.getUpiRrn() != null) tx.setUpiRrn(req.getUpiRrn());
        if (verifyResult.getPaymentMethod() != null) tx.setPaymentMethod(verifyResult.getPaymentMethod());

        PaymentTransaction saved = transactionRepository.save(tx);

        // If linked to Chit Enrolment, automatically record instalment in ledger!
        if (saved.getEnrolmentId() != null && saved.getInstalmentNumber() != null) {
            try {
                schemeService.recordPayment(
                        saved.getEnrolmentId(),
                        RecordPaymentRequest.builder()
                                .instalmentNumber(saved.getInstalmentNumber())
                                .amountPaise(saved.getAmountPaise())
                                .paymentMode(saved.getPaymentMethod())
                                .referenceId(saved.getReceiptNumber())
                                .narration("Instalment #" + saved.getInstalmentNumber() + " paid via " + saved.getGateway() + " (" + saved.getReceiptNumber() + ")")
                                .build(),
                        actorId,
                        actorType != null ? actorType : "SYSTEM"
                );
            } catch (Exception e) {
                log.warn("Automatic chit enrolment payment update encountered exception: {}", e.getMessage());
            }
        }

        reconLogRepository.save(PaymentReconciliationLog.builder()
                .tenantId(tenantId)
                .transactionId(saved.getId())
                .action("STATUS_UPDATED")
                .previousStatus(previousStatus)
                .newStatus("SUCCESS")
                .actorType(actorType != null ? actorType : "SYSTEM")
                .actorId(actorId)
                .notes("Payment verified and captured. Receipt: " + saved.getReceiptNumber())
                .build());

        auditService.record(
                tenantId,
                actorId,
                actorType != null ? actorType : "SYSTEM",
                "CONFIRM_PAYMENT",
                "PaymentTransaction",
                saved.getId().toString(),
                "{\"status\":\"" + previousStatus + "\"}",
                "{\"status\":\"SUCCESS\",\"amountPaise\":" + saved.getAmountPaise() + "}",
                null
        );

        return mapToTransactionResponse(saved);
    }

    // --- Webhook Ingestion ---

    @Transactional
    public PaymentTransactionResponse handleWebhook(String gatewayName, String orderId, String paymentId, String status, String rrn) {
        log.info("Processing gateway webhook: {} for order: {}", gatewayName, orderId);
        Optional<PaymentTransaction> optTx = transactionRepository.findAll().stream()
                .filter(t -> orderId.equalsIgnoreCase(t.getOrderId()) || orderId.equalsIgnoreCase(t.getGatewayOrderId()))
                .findFirst();

        if (optTx.isEmpty()) {
            log.warn("Webhook received for unknown order: {}", orderId);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found for webhook");
        }

        PaymentTransaction tx = optTx.get();
        TenantContext.setTenant(tx.getTenantId(), null);

        if ("SUCCESS".equalsIgnoreCase(status) || "captured".equalsIgnoreCase(status)) {
            return verifyAndCompletePayment(
                    VerifyPaymentRequest.builder()
                            .orderId(tx.getOrderId())
                            .gatewayPaymentId(paymentId)
                            .upiRrn(rrn)
                            .build(),
                    null,
                    "WEBHOOK"
            );
        } else if ("FAILED".equalsIgnoreCase(status)) {
            tx.setStatus("FAILED");
            tx.setFailureReason("Gateway reported payment failure via webhook");
            transactionRepository.save(tx);
        }

        return mapToTransactionResponse(tx);
    }

    // --- Manual Reconciliation ---

    @Transactional
    public PaymentTransactionResponse manualReconcile(UUID transactionId, ManualReconcileRequest req, UUID staffId) {
        UUID tenantId = TenantContext.getTenantId();
        PaymentTransaction tx = transactionRepository.findById(transactionId)
                .filter(t -> t.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        String prev = tx.getStatus();
        if ("RECONCILE".equalsIgnoreCase(req.getAction()) || "FORCE_SUCCESS".equalsIgnoreCase(req.getAction())) {
            tx.setStatus("RECONCILED");
            tx.setReconciledAt(OffsetDateTime.now());
            tx.setReconciledBy("MANUAL_STAFF");
        } else if ("FLAG_MISMATCH".equalsIgnoreCase(req.getAction())) {
            tx.setStatus("FAILED");
            tx.setFailureReason("Flagged as discrepancy during audit: " + req.getNotes());
        }

        PaymentTransaction saved = transactionRepository.save(tx);

        reconLogRepository.save(PaymentReconciliationLog.builder()
                .tenantId(tenantId)
                .transactionId(saved.getId())
                .action(req.getAction().toUpperCase())
                .previousStatus(prev)
                .newStatus(saved.getStatus())
                .actorType("STAFF")
                .actorId(staffId)
                .notes(req.getNotes() != null ? req.getNotes() : "Staff manual reconciliation")
                .build());

        return mapToTransactionResponse(saved);
    }

    // --- Background Auto-Reconciliation Worker ---

    @Scheduled(cron = "0 */15 * * * ?") // Every 15 minutes
    @Transactional
    public void runAutoReconciliationJob() {
        OffsetDateTime threshold = OffsetDateTime.now().minusMinutes(10);
        List<PaymentTransaction> pendingList = transactionRepository.findPendingTransactionsOlderThan(threshold);
        if (pendingList.isEmpty()) return;

        log.info("AURUM Auto-Reconciliation worker checking {} pending transactions", pendingList.size());
        for (PaymentTransaction tx : pendingList) {
            try {
                TenantContext.setTenant(tx.getTenantId(), null);
                PaymentGateway gateway = gatewayFactory.getGateway(tx.getGateway());
                var result = gateway.verifyPayment(tx.getOrderId(), tx.getGatewayPaymentId(), "auto_check", Map.of());
                if (result.isVerified()) {
                    tx.setStatus("RECONCILED");
                    tx.setReconciledAt(OffsetDateTime.now());
                    tx.setReconciledBy("POLLING_JOB");
                    transactionRepository.save(tx);
                }
            } catch (Exception e) {
                log.debug("Auto-reconciliation skip for tx {}: {}", tx.getOrderId(), e.getMessage());
            }
        }
    }

    // --- Receipt Printing & Export ---

    @Transactional(readOnly = true)
    public ThermalReceiptResponse getThermalReceipt(UUID transactionId, int paperWidthMm) {
        UUID tenantId = TenantContext.getTenantId();
        PaymentTransaction tx = transactionRepository.findById(transactionId)
                .filter(t -> t.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        var details = resolvePrintDetails(tx);
        byte[] escposBytes = receiptPrinterService.generateEscPosBytes(
                tx,
                details.storeName,
                details.gstin,
                details.address,
                details.phone,
                details.customerName,
                details.customerPhone,
                details.enrolmentNumber,
                details.planName,
                paperWidthMm
        );

        String printableText = receiptPrinterService.generatePrintableText(
                tx,
                details.storeName,
                details.gstin,
                details.customerName,
                details.customerPhone,
                details.enrolmentNumber,
                details.planName,
                paperWidthMm
        );

        return ThermalReceiptResponse.builder()
                .receiptNumber(tx.getReceiptNumber())
                .paperWidthMm(paperWidthMm)
                .escposBase64(java.util.Base64.getEncoder().encodeToString(escposBytes))
                .printableText(printableText)
                .build();
    }

    @Transactional(readOnly = true)
    public byte[] getReceiptPdfBytes(UUID transactionId) {
        UUID tenantId = TenantContext.getTenantId();
        PaymentTransaction tx = transactionRepository.findById(transactionId)
                .filter(t -> t.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        var details = resolvePrintDetails(tx);
        return invoicePdfService.generatePaymentReceiptPdf(
                tx,
                details.storeName,
                details.gstin,
                details.address,
                details.phone,
                details.customerName,
                details.customerPhone,
                details.enrolmentNumber,
                details.planName
        );
    }

    // --- Query Methods ---

    @Transactional(readOnly = true)
    public Page<PaymentTransactionResponse> searchTransactions(String status, Pageable pageable) {
        UUID tenantId = TenantContext.getTenantId();
        Page<PaymentTransaction> page = (status != null && !status.isBlank())
                ? transactionRepository.findByTenantIdAndStatus(tenantId, status.toUpperCase(), pageable)
                : transactionRepository.findByTenantId(tenantId, pageable);
        return page.map(this::mapToTransactionResponse);
    }

    @Transactional(readOnly = true)
    public PaymentTransactionResponse getTransactionById(UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        return transactionRepository.findById(id)
                .filter(t -> t.getTenantId().equals(tenantId))
                .map(this::mapToTransactionResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> getTransactionsByCustomerId(UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return transactionRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId)
                .stream().map(this::mapToTransactionResponse).toList();
    }

    // --- Mapping Helpers ---

    private PaymentOrderResponse mapToOrderResponse(PaymentTransaction tx) {
        TenantConfigDto config = tenantService.getTenantConfigById(tx.getTenantId()).orElse(null);
        String storeName = config != null ? (config.getDisplayName() != null ? config.getDisplayName() : config.getName()) : "AURUM Jewellers";
        String vpa = (config != null && config.getCode() != null) ? (config.getCode() + "@upi") : "aurum@upi";

        String upiIntent = upiPaymentService.buildUpiIntentUri(
                vpa, storeName, tx.getAmountPaise(), tx.getOrderId(), "Chit Instalment #" + tx.getInstalmentNumber()
        );
        String upiQrBase64 = upiPaymentService.generateUpiQrBase64(upiIntent, 300, 300);
        Map<String, String> deepLinks = upiPaymentService.generateDeepLinks(upiIntent);

        return PaymentOrderResponse.builder()
                .transactionId(tx.getId())
                .orderId(tx.getOrderId())
                .receiptNumber(tx.getReceiptNumber())
                .amountPaise(tx.getAmountPaise())
                .currency(tx.getCurrency())
                .gateway(tx.getGateway())
                .gatewayOrderId(tx.getGatewayOrderId())
                .status(tx.getStatus())
                .upiIntentUri(upiIntent)
                .upiQrBase64(upiQrBase64)
                .upiDeepLinks(deepLinks)
                .createdAt(tx.getCreatedAt())
                .build();
    }

    private PaymentTransactionResponse mapToTransactionResponse(PaymentTransaction tx) {
        String custName = null;
        String custPhone = null;
        if (tx.getCustomerId() != null) {
            Customer c = customerRepository.findById(tx.getCustomerId()).orElse(null);
            if (c != null) {
                custName = c.getName();
                custPhone = c.getPhone();
            }
        }

        String enrolNum = null;
        if (tx.getEnrolmentId() != null) {
            SchemeEnrolment e = enrolmentRepository.findById(tx.getEnrolmentId()).orElse(null);
            if (e != null) enrolNum = e.getEnrolmentNumber();
        }

        return PaymentTransactionResponse.builder()
                .id(tx.getId())
                .tenantId(tx.getTenantId())
                .orderId(tx.getOrderId())
                .customerId(tx.getCustomerId())
                .customerName(custName)
                .customerPhone(custPhone)
                .enrolmentId(tx.getEnrolmentId())
                .enrolmentNumber(enrolNum)
                .instalmentNumber(tx.getInstalmentNumber())
                .gateway(tx.getGateway())
                .gatewayOrderId(tx.getGatewayOrderId())
                .gatewayPaymentId(tx.getGatewayPaymentId())
                .amountPaise(tx.getAmountPaise())
                .currency(tx.getCurrency())
                .status(tx.getStatus())
                .paymentMethod(tx.getPaymentMethod())
                .upiVpa(tx.getUpiVpa())
                .upiRrn(tx.getUpiRrn())
                .receiptNumber(tx.getReceiptNumber())
                .failureReason(tx.getFailureReason())
                .reconciledAt(tx.getReconciledAt())
                .reconciledBy(tx.getReconciledBy())
                .createdAt(tx.getCreatedAt())
                .updatedAt(tx.getUpdatedAt())
                .build();
    }

    private static class PrintDetails {
        String storeName;
        String gstin;
        String address;
        String phone;
        String customerName;
        String customerPhone;
        String enrolmentNumber;
        String planName;
    }

    private PrintDetails resolvePrintDetails(PaymentTransaction tx) {
        PrintDetails pd = new PrintDetails();
        TenantConfigDto config = tenantService.getTenantConfigById(tx.getTenantId()).orElse(null);
        pd.storeName = config != null ? (config.getDisplayName() != null ? config.getDisplayName() : config.getName()) : "AURUM Jewellers";
        pd.gstin = "33AAAAA0000A1Z5";
        pd.address = "Main Bazaar, Jewellery Market";
        pd.phone = config != null ? config.getSupportPhone() : "+91 98400 12345";

        if (tx.getCustomerId() != null) {
            customerRepository.findById(tx.getCustomerId()).ifPresent(c -> {
                pd.customerName = c.getName();
                pd.customerPhone = c.getPhone();
            });
        }
        if (tx.getEnrolmentId() != null) {
            enrolmentRepository.findById(tx.getEnrolmentId()).ifPresent(e -> {
                pd.enrolmentNumber = e.getEnrolmentNumber();
                planRepository.findById(e.getSchemePlanId()).ifPresent(p -> pd.planName = p.getName());
            });
        }
        return pd;
    }
}

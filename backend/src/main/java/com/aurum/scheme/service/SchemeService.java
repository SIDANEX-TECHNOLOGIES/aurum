package com.aurum.scheme.service;

import com.aurum.audit.service.AuditService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.domain.CustomerTimelineEvent;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.customer.repo.CustomerTimelineEventRepository;
import com.aurum.scheme.api.SchemeDtos.*;
import com.aurum.scheme.domain.*;
import com.aurum.scheme.repo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SchemeService {

    private final SchemePlanRepository planRepository;
    private final SchemeEnrolmentRepository enrolmentRepository;
    private final SchemeInstalmentScheduleRepository scheduleRepository;
    private final SchemeLedgerEntryRepository ledgerRepository;
    private final RedemptionVoucherRepository voucherRepository;
    private final CustomerRepository customerRepository;
    private final CustomerTimelineEventRepository timelineRepository;
    private final SchemeScheduleGenerator scheduleGenerator;
    private final AuditService auditService;
    private final com.aurum.loyalty.service.LoyaltyService loyaltyService;
    private final com.aurum.loyalty.service.ReferralService referralService;
    private final com.aurum.loyalty.service.ScratchCardService scratchCardService;

    private final SecureRandom secureRandom = new SecureRandom();

    // --- Scheme Master ---

    @Transactional
    public SchemePlanResponse createSchemePlan(CreateSchemePlanRequest req) {
        UUID tenantId = TenantContext.getTenantId();
        if (planRepository.existsByTenantIdAndCode(tenantId, req.getCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Plan code already exists in this store");
        }

        SchemePlan plan = SchemePlan.builder()
                .tenantId(tenantId)
                .name(req.getName().trim())
                .code(req.getCode().trim().toUpperCase())
                .description(req.getDescription())
                .planType(req.getPlanType().trim().toUpperCase())
                .metal(req.getMetal() != null ? req.getMetal().trim().toUpperCase() : "GOLD")
                .durationMonths(req.getDurationMonths())
                .instalmentAmountPaise(req.getInstalmentAmountPaise())
                .minAmountPaise(req.getMinAmountPaise())
                .maxAmountPaise(req.getMaxAmountPaise())
                .dueDayRule(req.getDueDayRule() != null ? req.getDueDayRule() : "JOIN_DATE_ANNIVERSARY")
                .fixedDueDay(req.getFixedDueDay() != null ? req.getFixedDueDay() : 10)
                .graceDays(req.getGraceDays() != null ? req.getGraceDays() : 7)
                .lateFeeRule(req.getLateFeeRule() != null ? req.getLateFeeRule() : "NONE")
                .lateFeeValue(req.getLateFeeValue() != null ? req.getLateFeeValue() : 0L)
                .bonusRule(req.getBonusRule() != null ? req.getBonusRule() : "JEWELLER_PAYS_LAST_INSTALMENT")
                .bonusValue(req.getBonusValue() != null ? req.getBonusValue() : 0L)
                .maturityBenefitType(req.getMaturityBenefitType() != null ? req.getMaturityBenefitType() : "VOUCHER")
                .termsAndConditions(req.getTermsAndConditions())
                .branchApplicability(req.getBranchApplicability() != null ? req.getBranchApplicability() : "[]")
                .active(true)
                .build();

        SchemePlan saved = planRepository.save(plan);
        return mapPlanToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SchemePlanResponse> getSchemePlans(boolean activeOnly) {
        UUID tenantId = TenantContext.getTenantId();
        List<SchemePlan> plans = activeOnly
                ? planRepository.findByTenantIdAndActiveTrue(tenantId)
                : planRepository.findByTenantId(tenantId);
        return plans.stream().map(this::mapPlanToResponse).toList();
    }

    @Transactional(readOnly = true)
    public SchemePlanResponse getSchemePlanById(UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        return planRepository.findById(id)
                .filter(p -> p.getTenantId().equals(tenantId))
                .map(this::mapPlanToResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme plan not found"));
    }

    @Transactional(readOnly = true)
    public PreviewScheduleResponse previewSchedule(UUID planId, LocalDate startDate, Long commitmentPaise) {
        UUID tenantId = TenantContext.getTenantId();
        SchemePlan plan = planRepository.findById(planId)
                .filter(p -> p.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme plan not found"));

        LocalDate start = startDate != null ? startDate : LocalDate.now();
        return scheduleGenerator.generatePreview(plan, start, commitmentPaise);
    }

    // --- Enrolment ---

    @Transactional
    public SchemeEnrolmentResponse enrolCustomer(EnrolSchemeRequest req, UUID actorId, String actorType) {
        UUID tenantId = TenantContext.getTenantId();

        SchemePlan plan = planRepository.findById(req.getSchemePlanId())
                .filter(p -> p.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme plan not found"));

        Customer customer = customerRepository.findById(req.getCustomerId())
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));

        LocalDate startDate = req.getStartDate() != null ? req.getStartDate() : LocalDate.now();
        LocalDate maturityDate = startDate.plusMonths(plan.getDurationMonths());

        Long commitment = req.getMonthlyCommitmentPaise() != null ? req.getMonthlyCommitmentPaise()
                : (plan.getInstalmentAmountPaise() != null ? plan.getInstalmentAmountPaise() : 500000L);

        // Generate Account Number
        long count = enrolmentRepository.countByTenantId(tenantId);
        int year = LocalDate.now().getYear();
        String enrolmentNumber = String.format("SN-%d-%05d", year, count + 1);

        SchemeEnrolment enrolment = SchemeEnrolment.builder()
                .tenantId(tenantId)
                .enrolmentNumber(enrolmentNumber)
                .schemePlanId(plan.getId())
                .customerId(customer.getId())
                .branchId(req.getBranchId())
                .startDate(startDate)
                .maturityDate(maturityDate)
                .status("ACTIVE")
                .monthlyCommitmentPaise(commitment)
                .totalPaidPaise(0L)
                .totalWeightGrams(BigDecimal.ZERO)
                .bonusEarnedPaise(0L)
                .nomineeName(req.getNomineeName() != null ? req.getNomineeName() : customer.getNomineeName())
                .nomineeRelationship(req.getNomineeRelationship() != null ? req.getNomineeRelationship() : customer.getNomineeRelationship())
                .nomineePhone(req.getNomineePhone() != null ? req.getNomineePhone() : customer.getNomineePhone())
                .createdBy(actorId)
                .build();

        SchemeEnrolment savedEnrolment = enrolmentRepository.save(enrolment);

        // Generate & Save Instalment Schedules
        List<SchemeInstalmentSchedule> schedules = scheduleGenerator.generateEnrolmentSchedules(
                tenantId, savedEnrolment.getId(), plan, startDate, commitment);
        scheduleRepository.saveAll(schedules);

        // Append to Ledger (Initial Enrolment Entry)
        appendLedgerEntry(
                tenantId,
                savedEnrolment.getId(),
                "ENROLMENT",
                0L,
                BigDecimal.ZERO,
                0L,
                enrolmentNumber,
                "Enrolled in " + plan.getName() + " with commitment ₹" + (commitment / 100),
                actorType,
                actorId
        );

        // Append to Customer Timeline
        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(customer.getId())
                .eventType("SCHEME_ENROLLED")
                .title("Enrolled in " + plan.getName())
                .description("Account Number: " + enrolmentNumber + ". Monthly commitment ₹" + (commitment / 100))
                .actorType(actorType != null ? actorType : "STAFF")
                .actorId(actorId)
                .build());

        // Audit Log
        auditService.record(
                tenantId,
                actorId != null ? actorId : customer.getId(),
                actorType != null ? actorType : "STAFF",
                "ENROL_SCHEME",
                "SchemeEnrolment",
                savedEnrolment.getId().toString(),
                null,
                "{\"enrolmentNumber\":\"" + enrolmentNumber + "\",\"planCode\":\"" + plan.getCode() + "\"}",
                null
        );

        return mapEnrolmentToResponse(savedEnrolment, plan, customer);
    }

    // --- Instalment Payment & Weight Conversion ---

    @Transactional
    public ChitLedgerReportResponse recordPayment(UUID enrolmentId, RecordPaymentRequest req, UUID actorId, String actorType) {
        UUID tenantId = TenantContext.getTenantId();

        SchemeEnrolment enrolment = enrolmentRepository.findById(enrolmentId)
                .filter(e -> e.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chit enrolment not found"));

        if (!"ACTIVE".equals(enrolment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot accept payment for " + enrolment.getStatus() + " enrolment");
        }

        SchemePlan plan = planRepository.findById(enrolment.getSchemePlanId()).orElseThrow();
        Customer customer = customerRepository.findById(enrolment.getCustomerId()).orElseThrow();

        SchemeInstalmentSchedule schedule = scheduleRepository
                .findByTenantIdAndEnrolmentIdAndInstalmentNumber(tenantId, enrolmentId, req.getInstalmentNumber())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Instalment schedule not found for number " + req.getInstalmentNumber()));

        BigDecimal gramsCredited = BigDecimal.ZERO;
        Long rateUsed = req.getMetalRatePaisePerGram();

        // If weight accumulation scheme, convert payment to grams using rate per gram
        if ("WEIGHT_ACCUMULATION".equalsIgnoreCase(plan.getPlanType())) {
            if (rateUsed == null || rateUsed <= 0) {
                // Fallback default board rate: ₹6,850/g = 685000 paise
                rateUsed = 685000L;
            }
            gramsCredited = BigDecimal.valueOf(req.getAmountPaise())
                    .divide(BigDecimal.valueOf(rateUsed), 3, RoundingMode.HALF_UP);
        }

        // Update Schedule
        schedule.setPaidAmountPaise(schedule.getPaidAmountPaise() + req.getAmountPaise());
        schedule.setPaidWeightGrams(schedule.getPaidWeightGrams().add(gramsCredited));
        schedule.setMetalRatePaisePerGram(rateUsed);
        schedule.setStatus("PAID");
        schedule.setPaidAt(OffsetDateTime.now());
        scheduleRepository.save(schedule);

        // Update Enrolment Totals
        enrolment.setTotalPaidPaise(enrolment.getTotalPaidPaise() + req.getAmountPaise());
        enrolment.setTotalWeightGrams(enrolment.getTotalWeightGrams().add(gramsCredited));

        // Check if all instalments are paid -> Transition to MATURED
        List<SchemeInstalmentSchedule> allSchedules = scheduleRepository
                .findByTenantIdAndEnrolmentIdOrderByInstalmentNumberAsc(tenantId, enrolmentId);
        boolean allPaid = allSchedules.stream().allMatch(s -> "PAID".equals(s.getStatus()) || "WAIVED".equals(s.getStatus()));
        if (allPaid) {
            enrolment.setStatus("MATURED");
            long bonus = scheduleGenerator.calculateEstimatedBonus(plan, enrolment.getTotalPaidPaise(), enrolment.getMonthlyCommitmentPaise());
            enrolment.setBonusEarnedPaise(bonus);
        }
        enrolmentRepository.save(enrolment);

        // Append to Double-Entry Append-Only Ledger
        appendLedgerEntry(
                tenantId,
                enrolmentId,
                "PAYMENT",
                req.getAmountPaise(),
                gramsCredited,
                rateUsed != null ? rateUsed : 0L,
                req.getReferenceId() != null ? req.getReferenceId() : ("REC-" + System.currentTimeMillis()),
                req.getNarration() != null ? req.getNarration() : ("Instalment #" + req.getInstalmentNumber() + " payment via " + req.getPaymentMode()),
                actorType,
                actorId
        );

        // Customer Timeline Event
        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(customer.getId())
                .eventType("PAYMENT_MADE")
                .title("Instalment #" + req.getInstalmentNumber() + " Paid (₹" + (req.getAmountPaise() / 100) + ")")
                .description("Paid for " + enrolment.getEnrolmentNumber() + (gramsCredited.compareTo(BigDecimal.ZERO) > 0 ? " • " + gramsCredited + "g credited" : ""))
                .actorType(actorType != null ? actorType : "STAFF")
                .actorId(actorId)
                .build());

        // Audit Log
        auditService.record(
                tenantId,
                actorId != null ? actorId : customer.getId(),
                actorType != null ? actorType : "STAFF",
                "SCHEME_PAYMENT",
                "SchemeEnrolment",
                enrolment.getId().toString(),
                null,
                "{\"instalmentNumber\":" + req.getInstalmentNumber() + ",\"amountPaise\":" + req.getAmountPaise() + "}",
                null
        );

        // Loyalty, Referrals & Gamified Scratch Card Hooks
        try {
            long ptsToAward = Math.max(10L, req.getAmountPaise() / 10000L); // 1 pt per ₹100
            loyaltyService.awardPoints(
                    tenantId,
                    customer.getId(),
                    ptsToAward,
                    "EARN",
                    "SCHEME_INSTALMENT",
                    enrolment.getEnrolmentNumber(),
                    "Instalment #" + req.getInstalmentNumber() + " payment reward",
                    null,
                    actorId
            );
            referralService.qualifyReferral(tenantId, customer.getId());
            scratchCardService.issueScratchCard(
                    tenantId,
                    customer.getId(),
                    "TIMELY_INSTALMENT",
                    "Chit Instalment #" + req.getInstalmentNumber() + " Lucky Card",
                    25L, 100L, 30
            );
        } catch (Exception ex) {
            log.warn("Loyalty hooks failed for customer {}: {}", customer.getId(), ex.getMessage());
        }

        return getChitLedgerReport(enrolmentId);
    }

    // --- Ledger Report & Statements ---

    @Transactional(readOnly = true)
    public ChitLedgerReportResponse getChitLedgerReport(UUID enrolmentId) {
        UUID tenantId = TenantContext.getTenantId();
        SchemeEnrolment enrolment = enrolmentRepository.findById(enrolmentId)
                .filter(e -> e.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chit enrolment not found"));

        SchemePlan plan = planRepository.findById(enrolment.getSchemePlanId()).orElseThrow();
        Customer customer = customerRepository.findById(enrolment.getCustomerId()).orElseThrow();

        List<SchemeInstalmentSchedule> schedules = scheduleRepository
                .findByTenantIdAndEnrolmentIdOrderByInstalmentNumberAsc(tenantId, enrolmentId);
        List<SchemeLedgerEntry> entries = ledgerRepository
                .findByTenantIdAndEnrolmentIdOrderByEntryNumberAsc(tenantId, enrolmentId);

        long totalExpected = schedules.stream().mapToLong(SchemeInstalmentSchedule::getExpectedAmountPaise).sum();
        long totalPaid = enrolment.getTotalPaidPaise();
        long pending = Math.max(0, totalExpected - totalPaid);
        int completed = (int) schedules.stream().filter(s -> "PAID".equals(s.getStatus()) || "WAIVED".equals(s.getStatus())).count();

        return ChitLedgerReportResponse.builder()
                .enrolment(mapEnrolmentToResponse(enrolment, plan, customer))
                .schedules(schedules.stream().map(this::mapScheduleToResponse).toList())
                .ledgerEntries(entries.stream().map(this::mapLedgerToResponse).toList())
                .totalExpectedPaise(totalExpected)
                .totalPaidPaise(totalPaid)
                .balancePendingPaise(pending)
                .totalWeightGrams(enrolment.getTotalWeightGrams())
                .bonusPaise(enrolment.getBonusEarnedPaise())
                .completedInstalments(completed)
                .totalInstalments(plan.getDurationMonths())
                .build();
    }

    @Transactional(readOnly = true)
    public List<SchemeEnrolmentResponse> getEnrolmentsByCustomerId(UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        Customer customer = customerRepository.findById(customerId).orElseThrow();
        return enrolmentRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId)
                .stream()
                .map(e -> {
                    SchemePlan plan = planRepository.findById(e.getSchemePlanId()).orElse(null);
                    return mapEnrolmentToResponse(e, plan, customer);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<SchemeEnrolmentResponse> searchEnrolments(String status, Pageable pageable) {
        UUID tenantId = TenantContext.getTenantId();
        Page<SchemeEnrolment> page = status != null && !status.isBlank()
                ? enrolmentRepository.findByTenantIdAndStatus(tenantId, status, pageable)
                : enrolmentRepository.findByTenantId(tenantId, pageable);

        return page.map(e -> {
            SchemePlan plan = planRepository.findById(e.getSchemePlanId()).orElse(null);
            Customer customer = customerRepository.findById(e.getCustomerId()).orElse(null);
            return mapEnrolmentToResponse(e, plan, customer);
        });
    }

    // --- Redemption & Vouchers ---

    @Transactional
    public RedemptionVoucherResponse requestRedemption(UUID enrolmentId, RequestRedemptionRequest req, UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();

        SchemeEnrolment enrolment = enrolmentRepository.findById(enrolmentId)
                .filter(e -> e.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enrolment not found"));

        if (!"MATURED".equals(enrolment.getStatus()) && !"ACTIVE".equals(enrolment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enrolment is in " + enrolment.getStatus() + " state. Must be MATURED or ACTIVE for redemption.");
        }

        SchemePlan plan = planRepository.findById(enrolment.getSchemePlanId()).orElseThrow();
        Customer customer = customerRepository.findById(enrolment.getCustomerId()).orElseThrow();

        // Calculate Redemption Value
        long voucherAmount = enrolment.getTotalPaidPaise() + enrolment.getBonusEarnedPaise();
        BigDecimal goldWeight = enrolment.getTotalWeightGrams();

        // Generate Voucher Code & QR Verification Token
        String voucherCode = String.format("VOUCH-%s-%04d", plan.getCode(), 1000 + secureRandom.nextInt(9000));
        String qrToken = UUID.randomUUID().toString().replace("-", "");

        RedemptionVoucher voucher = RedemptionVoucher.builder()
                .tenantId(tenantId)
                .voucherCode(voucherCode)
                .enrolmentId(enrolment.getId())
                .customerId(customer.getId())
                .benefitType(plan.getMaturityBenefitType())
                .voucherAmountPaise(voucherAmount)
                .goldWeightGrams(goldWeight)
                .status("PENDING_APPROVAL")
                .qrVerificationToken(qrToken)
                .requestedFulfillment(req.getRequestedFulfillment() != null ? req.getRequestedFulfillment() : "STORE_PICKUP")
                .expiryDate(LocalDate.now().plusMonths(6)) // 6 months voucher validity
                .build();

        RedemptionVoucher saved = voucherRepository.save(voucher);

        // Timeline Event
        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(customer.getId())
                .eventType("REDEMPTION_REQUESTED")
                .title("Redemption Requested for " + enrolment.getEnrolmentNumber())
                .description("Voucher " + voucherCode + " requested for value ₹" + (voucherAmount / 100))
                .actorType("CUSTOMER")
                .actorId(customerId)
                .build());

        return mapVoucherToResponse(saved, enrolment, customer);
    }

    @Transactional
    public RedemptionVoucherResponse reviewRedemption(UUID voucherId, ReviewRedemptionRequest req, UUID staffId) {
        UUID tenantId = TenantContext.getTenantId();
        RedemptionVoucher voucher = voucherRepository.findById(voucherId)
                .filter(v -> v.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Voucher not found"));

        String status = req.getStatus().trim().toUpperCase();
        if (!"ACTIVE".equals(status) && !"REJECTED".equals(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Review status must be ACTIVE or REJECTED");
        }

        voucher.setStatus(status);
        voucher.setApprovedBy(staffId);
        voucher.setApprovedAt(OffsetDateTime.now());
        RedemptionVoucher saved = voucherRepository.save(voucher);

        SchemeEnrolment enrolment = enrolmentRepository.findById(voucher.getEnrolmentId()).orElseThrow();
        Customer customer = customerRepository.findById(voucher.getCustomerId()).orElseThrow();

        if ("ACTIVE".equals(status)) {
            // Append REDEMPTION to ledger
            appendLedgerEntry(
                    tenantId,
                    enrolment.getId(),
                    "REDEMPTION",
                    voucher.getVoucherAmountPaise(),
                    voucher.getGoldWeightGrams(),
                    0L,
                    voucher.getVoucherCode(),
                    "Redemption approved. Voucher code: " + voucher.getVoucherCode(),
                    "STAFF",
                    staffId
            );

            timelineRepository.save(CustomerTimelineEvent.builder()
                    .tenantId(tenantId)
                    .customerId(customer.getId())
                    .eventType("REDEMPTION_APPROVED")
                    .title("Voucher " + voucher.getVoucherCode() + " Approved")
                    .description("Ready for redemption in store or online.")
                    .actorType("STAFF")
                    .actorId(staffId)
                    .build());
        }

        auditService.record(
                tenantId,
                staffId,
                "STAFF",
                status.equals("ACTIVE") ? "APPROVE_REDEMPTION" : "REJECT_REDEMPTION",
                "RedemptionVoucher",
                voucher.getId().toString(),
                null,
                "{\"voucherCode\":\"" + voucher.getVoucherCode() + "\",\"status\":\"" + status + "\"}",
                null
        );

        return mapVoucherToResponse(saved, enrolment, customer);
    }

    @Transactional
    public RedemptionVoucherResponse consumeVoucher(ConsumeVoucherRequest req, UUID staffId) {
        UUID tenantId = TenantContext.getTenantId();
        String tokenOrCode = req.getTokenOrCode().trim();

        RedemptionVoucher voucher = voucherRepository.findByTenantIdAndQrVerificationToken(tenantId, tokenOrCode)
                .or(() -> voucherRepository.findByTenantIdAndVoucherCode(tenantId, tokenOrCode))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Voucher not found for code / QR token"));

        if (!"ACTIVE".equals(voucher.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Voucher is not ACTIVE (current: " + voucher.getStatus() + ")");
        }

        if (voucher.getExpiryDate().isBefore(LocalDate.now())) {
            voucher.setStatus("EXPIRED");
            voucherRepository.save(voucher);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Voucher has expired on " + voucher.getExpiryDate());
        }

        voucher.setStatus("CONSUMED");
        voucher.setConsumedAt(OffsetDateTime.now());
        voucher.setConsumedByStaffId(staffId);
        voucher.setConsumedAtBranchId(req.getBranchId());
        RedemptionVoucher saved = voucherRepository.save(voucher);

        SchemeEnrolment enrolment = enrolmentRepository.findById(voucher.getEnrolmentId()).orElseThrow();
        enrolment.setStatus("REDEEMED");
        enrolment.setClosedAt(OffsetDateTime.now());
        enrolment.setClosingReason("Voucher consumed in store at branch " + req.getBranchId());
        enrolmentRepository.save(enrolment);

        // Ledger Entry: CLOSURE
        appendLedgerEntry(
                tenantId,
                enrolment.getId(),
                "CLOSURE",
                0L,
                BigDecimal.ZERO,
                0L,
                voucher.getVoucherCode(),
                "Chit closed upon full voucher redemption in store.",
                "STAFF",
                staffId
        );

        Customer customer = customerRepository.findById(voucher.getCustomerId()).orElseThrow();
        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(customer.getId())
                .eventType("SCHEME_CLOSED")
                .title("Chit Account " + enrolment.getEnrolmentNumber() + " Closed & Redeemed")
                .description("Voucher " + voucher.getVoucherCode() + " successfully consumed at store.")
                .actorType("STAFF")
                .actorId(staffId)
                .build());

        auditService.record(
                tenantId,
                staffId,
                "STAFF",
                "CONSUME_VOUCHER",
                "RedemptionVoucher",
                voucher.getId().toString(),
                "{\"status\":\"ACTIVE\"}",
                "{\"status\":\"CONSUMED\"}",
                null
        );

        return mapVoucherToResponse(saved, enrolment, customer);
    }

    @Transactional(readOnly = true)
    public Page<RedemptionVoucherResponse> getPendingVouchers(Pageable pageable) {
        UUID tenantId = TenantContext.getTenantId();
        return voucherRepository.findByTenantIdAndStatus(tenantId, "PENDING_APPROVAL", pageable)
                .map(v -> {
                    SchemeEnrolment enrolment = enrolmentRepository.findById(v.getEnrolmentId()).orElse(null);
                    Customer customer = customerRepository.findById(v.getCustomerId()).orElse(null);
                    return mapVoucherToResponse(v, enrolment, customer);
                });
    }

    @Transactional(readOnly = true)
    public RedemptionVoucherResponse getVoucherById(UUID voucherId) {
        UUID tenantId = TenantContext.getTenantId();
        RedemptionVoucher voucher = voucherRepository.findById(voucherId)
                .filter(v -> v.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Voucher not found"));
        SchemeEnrolment enrolment = enrolmentRepository.findById(voucher.getEnrolmentId()).orElse(null);
        Customer customer = customerRepository.findById(voucher.getCustomerId()).orElse(null);
        return mapVoucherToResponse(voucher, enrolment, customer);
    }

    @Transactional(readOnly = true)
    public List<RedemptionVoucherResponse> getVouchersByEnrolment(UUID enrolmentId) {
        UUID tenantId = TenantContext.getTenantId();
        return voucherRepository.findByTenantIdAndEnrolmentId(tenantId, enrolmentId)
                .stream()
                .map(v -> {
                    SchemeEnrolment enrolment = enrolmentRepository.findById(v.getEnrolmentId()).orElse(null);
                    Customer customer = customerRepository.findById(v.getCustomerId()).orElse(null);
                    return mapVoucherToResponse(v, enrolment, customer);
                })
                .toList();
    }

    // --- Nightly Scheduled Job (Overdue & Maturity Detector) ---

    @Scheduled(cron = "0 0 1 * * ?") // Daily at 1:00 AM
    @Transactional
    public void runNightlyOverdueAndMaturityEngine() {
        LocalDate today = LocalDate.now();
        log.info("Running AURUM Nightly Chit Engine for date {}", today);

        // 1. Detect matured enrolments
        List<SchemePlan> plans = planRepository.findAll();
        for (SchemePlan plan : plans) {
            UUID tenantId = plan.getTenantId();
            List<SchemeEnrolment> maturedList = enrolmentRepository.findMaturedEnrolments(tenantId, today);
            for (SchemeEnrolment e : maturedList) {
                e.setStatus("MATURED");
                long bonus = scheduleGenerator.calculateEstimatedBonus(plan, e.getTotalPaidPaise(), e.getMonthlyCommitmentPaise());
                e.setBonusEarnedPaise(bonus);
                enrolmentRepository.save(e);

                appendLedgerEntry(
                        tenantId,
                        e.getId(),
                        "BONUS",
                        bonus,
                        BigDecimal.ZERO,
                        0L,
                        "BONUS-" + e.getEnrolmentNumber(),
                        "Maturity bonus credited upon schedule completion",
                        "SYSTEM",
                        null
                );
            }

            // 2. Mark overdue schedules and assess late fees
            List<SchemeInstalmentSchedule> overdueList = scheduleRepository.findOverdueSchedules(tenantId, today);
            for (SchemeInstalmentSchedule s : overdueList) {
                s.setStatus("OVERDUE");
                long lateFee = scheduleGenerator.calculateLateFee(plan, s.getExpectedAmountPaise());
                if (lateFee > 0 && s.getLateFeeAssessedPaise() == 0) {
                    s.setLateFeeAssessedPaise(lateFee);
                    appendLedgerEntry(
                            tenantId,
                            s.getEnrolmentId(),
                            "LATE_FEE",
                            lateFee,
                            BigDecimal.ZERO,
                            0L,
                            "LATE-FEE-" + s.getInstalmentNumber(),
                            "Late fee assessed for overdue instalment #" + s.getInstalmentNumber(),
                            "SYSTEM",
                            null
                    );
                }
                scheduleRepository.save(s);
            }
        }
    }

    // --- Helper Methods ---

    private void appendLedgerEntry(
            UUID tenantId, UUID enrolmentId, String entryType, Long amountPaise,
            BigDecimal grams, Long rate, String refId, String narration,
            String actorType, UUID actorId) {
        long nextEntryNum = ledgerRepository.findMaxEntryNumber(tenantId, enrolmentId) + 1;
        var latest = ledgerRepository.findLatestEntry(tenantId, enrolmentId);

        long prevBalPaise = latest.map(SchemeLedgerEntry::getRunningBalancePaise).orElse(0L);
        BigDecimal prevBalGrams = latest.map(SchemeLedgerEntry::getRunningBalanceGrams).orElse(BigDecimal.ZERO);

        long newBalPaise = prevBalPaise + (amountPaise != null ? amountPaise : 0L);
        BigDecimal newBalGrams = prevBalGrams.add(grams != null ? grams : BigDecimal.ZERO);

        SchemeLedgerEntry entry = SchemeLedgerEntry.builder()
                .tenantId(tenantId)
                .enrolmentId(enrolmentId)
                .entryNumber(nextEntryNum)
                .entryType(entryType)
                .amountPaise(amountPaise != null ? amountPaise : 0L)
                .metalWeightGrams(grams != null ? grams : BigDecimal.ZERO)
                .metalRatePaisePerGram(rate != null ? rate : 0L)
                .runningBalancePaise(newBalPaise)
                .runningBalanceGrams(newBalGrams)
                .referenceId(refId)
                .narration(narration)
                .actorType(actorType != null ? actorType : "SYSTEM")
                .actorId(actorId)
                .build();

        ledgerRepository.save(entry);
    }

    private SchemePlanResponse mapPlanToResponse(SchemePlan p) {
        return SchemePlanResponse.builder()
                .id(p.getId())
                .tenantId(p.getTenantId())
                .name(p.getName())
                .code(p.getCode())
                .description(p.getDescription())
                .planType(p.getPlanType())
                .metal(p.getMetal())
                .durationMonths(p.getDurationMonths())
                .instalmentAmountPaise(p.getInstalmentAmountPaise())
                .minAmountPaise(p.getMinAmountPaise())
                .maxAmountPaise(p.getMaxAmountPaise())
                .dueDayRule(p.getDueDayRule())
                .fixedDueDay(p.getFixedDueDay())
                .graceDays(p.getGraceDays())
                .lateFeeRule(p.getLateFeeRule())
                .lateFeeValue(p.getLateFeeValue())
                .bonusRule(p.getBonusRule())
                .bonusValue(p.getBonusValue())
                .maturityBenefitType(p.getMaturityBenefitType())
                .termsAndConditions(p.getTermsAndConditions())
                .active(p.getActive())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private SchemeEnrolmentResponse mapEnrolmentToResponse(SchemeEnrolment e, SchemePlan plan, Customer customer) {
        return SchemeEnrolmentResponse.builder()
                .id(e.getId())
                .tenantId(e.getTenantId())
                .enrolmentNumber(e.getEnrolmentNumber())
                .schemePlanId(e.getSchemePlanId())
                .planName(plan != null ? plan.getName() : "Scheme")
                .planType(plan != null ? plan.getPlanType() : "AMOUNT_FIXED")
                .metal(plan != null ? plan.getMetal() : "GOLD")
                .customerId(e.getCustomerId())
                .customerName(customer != null ? customer.getName() : "Customer")
                .customerPhone(customer != null ? customer.getPhone() : "")
                .branchId(e.getBranchId())
                .startDate(e.getStartDate())
                .maturityDate(e.getMaturityDate())
                .status(e.getStatus())
                .monthlyCommitmentPaise(e.getMonthlyCommitmentPaise())
                .totalPaidPaise(e.getTotalPaidPaise())
                .totalWeightGrams(e.getTotalWeightGrams())
                .bonusEarnedPaise(e.getBonusEarnedPaise())
                .nomineeName(e.getNomineeName())
                .nomineeRelationship(e.getNomineeRelationship())
                .createdAt(e.getCreatedAt())
                .build();
    }

    private InstalmentScheduleResponse mapScheduleToResponse(SchemeInstalmentSchedule s) {
        return InstalmentScheduleResponse.builder()
                .id(s.getId())
                .instalmentNumber(s.getInstalmentNumber())
                .dueDate(s.getDueDate())
                .gracePeriodEndDate(s.getGracePeriodEndDate())
                .expectedAmountPaise(s.getExpectedAmountPaise())
                .paidAmountPaise(s.getPaidAmountPaise())
                .paidWeightGrams(s.getPaidWeightGrams())
                .metalRatePaisePerGram(s.getMetalRatePaisePerGram())
                .status(s.getStatus())
                .paidAt(s.getPaidAt())
                .lateFeeAssessedPaise(s.getLateFeeAssessedPaise())
                .build();
    }

    private SchemeLedgerEntryResponse mapLedgerToResponse(SchemeLedgerEntry l) {
        return SchemeLedgerEntryResponse.builder()
                .id(l.getId())
                .entryNumber(l.getEntryNumber())
                .entryType(l.getEntryType())
                .amountPaise(l.getAmountPaise())
                .metalWeightGrams(l.getMetalWeightGrams())
                .metalRatePaisePerGram(l.getMetalRatePaisePerGram())
                .runningBalancePaise(l.getRunningBalancePaise())
                .runningBalanceGrams(l.getRunningBalanceGrams())
                .referenceId(l.getReferenceId())
                .narration(l.getNarration())
                .actorType(l.getActorType())
                .createdAt(l.getCreatedAt())
                .build();
    }

    private RedemptionVoucherResponse mapVoucherToResponse(RedemptionVoucher v, SchemeEnrolment e, Customer c) {
        return RedemptionVoucherResponse.builder()
                .id(v.getId())
                .voucherCode(v.getVoucherCode())
                .enrolmentId(v.getEnrolmentId())
                .enrolmentNumber(e != null ? e.getEnrolmentNumber() : "")
                .customerId(v.getCustomerId())
                .customerName(c != null ? c.getName() : "")
                .benefitType(v.getBenefitType())
                .voucherAmountPaise(v.getVoucherAmountPaise())
                .goldWeightGrams(v.getGoldWeightGrams())
                .status(v.getStatus())
                .qrVerificationToken(v.getQrVerificationToken())
                .requestedFulfillment(v.getRequestedFulfillment())
                .expiryDate(v.getExpiryDate())
                .approvedAt(v.getApprovedAt())
                .consumedAt(v.getConsumedAt())
                .createdAt(v.getCreatedAt())
                .build();
    }
}

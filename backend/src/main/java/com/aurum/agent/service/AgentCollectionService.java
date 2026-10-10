package com.aurum.agent.service;

import com.aurum.agent.api.AgentDtos;
import com.aurum.agent.domain.AgentCashHandover;
import com.aurum.agent.domain.AgentCollection;
import com.aurum.agent.domain.AgentCollectionVisit;
import com.aurum.agent.domain.AgentCustomerAssignment;
import com.aurum.agent.domain.AgentProfile;
import com.aurum.agent.repo.AgentCashHandoverRepository;
import com.aurum.agent.repo.AgentCollectionRepository;
import com.aurum.agent.repo.AgentCollectionVisitRepository;
import com.aurum.agent.repo.AgentCustomerAssignmentRepository;
import com.aurum.agent.repo.AgentProfileRepository;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.digigold.api.DigiGoldDtos;
import com.aurum.digigold.service.DigiGoldService;
import com.aurum.scheme.api.SchemeDtos;
import com.aurum.scheme.domain.SchemeEnrolment;
import com.aurum.scheme.repo.SchemeEnrolmentRepository;
import com.aurum.scheme.service.SchemeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AgentCollectionService {

    private final AgentProfileRepository agentProfileRepository;
    private final AgentCustomerAssignmentRepository assignmentRepository;
    private final AgentCollectionRepository collectionRepository;
    private final AgentCollectionVisitRepository visitRepository;
    private final AgentCashHandoverRepository handoverRepository;
    private final CustomerRepository customerRepository;
    private final SchemeEnrolmentRepository enrolmentRepository;
    private final SchemeService schemeService;
    private final DigiGoldService digiGoldService;

    @Transactional
    public AgentProfile getOrCreateAgentProfile(UUID tenantId, UUID staffId) {
        return agentProfileRepository.findByTenantIdAndStaffId(tenantId, staffId)
                .orElseGet(() -> {
                    AgentProfile profile = AgentProfile.builder()
                            .tenantId(tenantId)
                            .staffId(staffId)
                            .assignedArea("Showroom Sector 1")
                            .dailyTargetPaise(5000000L) // ₹50,000
                            .commissionRateBps(100)
                            .cashInHandPaise(0L)
                            .active(true)
                            .build();
                    return agentProfileRepository.save(profile);
                });
    }

    @Transactional(readOnly = true)
    public List<AgentDtos.DueCustomerItem> getTodayRoute(UUID tenantId, UUID agentId) {
        List<AgentCustomerAssignment> assignments = assignmentRepository
                .findByTenantIdAndAgentIdAndActiveTrueOrderByRouteOrderAsc(tenantId, agentId);

        List<AgentDtos.DueCustomerItem> route = new ArrayList<>();

        for (AgentCustomerAssignment a : assignments) {
            Customer cust = customerRepository.findById(a.getCustomerId()).orElse(null);
            if (cust == null) continue;

            // Check active scheme enrolments
            List<SchemeEnrolment> enrolments = enrolmentRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, cust.getId());
            if (!enrolments.isEmpty()) {
                SchemeEnrolment se = enrolments.get(0);
                route.add(AgentDtos.DueCustomerItem.builder()
                        .customerId(cust.getId())
                        .customerName(cust.getName())
                        .customerPhone(cust.getPhone())
                        .address(cust.getAddressLine1() != null ? cust.getAddressLine1() : "Main Road, Sector 4")
                        .area(a.getPreferredTimeSlot() != null ? a.getPreferredTimeSlot() : "Morning")
                        .routeOrder(a.getRouteOrder())
                        .enrolmentId(se.getId())
                        .planName(se.getEnrolmentNumber())
                        .instalmentNumber(2)
                        .dueAmountPaise(se.getMonthlyCommitmentPaise())
                        .overdueDays(3)
                        .metalGramsExpected(new BigDecimal("0.730"))
                        .preferredTimeSlot(a.getPreferredTimeSlot())
                        .build());
            } else {
                route.add(AgentDtos.DueCustomerItem.builder()
                        .customerId(cust.getId())
                        .customerName(cust.getName())
                        .customerPhone(cust.getPhone())
                        .address(cust.getAddressLine1() != null ? cust.getAddressLine1() : "Commercial St")
                        .area("Zone A")
                        .routeOrder(a.getRouteOrder())
                        .dueAmountPaise(100000L) // ₹1,000 Digi Gold topup suggestion
                        .overdueDays(0)
                        .preferredTimeSlot(a.getPreferredTimeSlot())
                        .build());
            }
        }
        return route;
    }

    @Transactional
    public AgentDtos.BatchCollectionSyncResponse syncCollections(
            UUID tenantId, UUID agentId, AgentDtos.BatchCollectionSyncRequest request
    ) {
        AgentProfile agent = agentProfileRepository.findByTenantIdAndId(tenantId, agentId)
                .orElseThrow(() -> new IllegalArgumentException("Agent not found"));

        List<AgentDtos.CollectionReceiptResponse> receipts = new ArrayList<>();

        for (AgentDtos.RecordCollectionRequest r : request.getCollections()) {
            // 1. Idempotency Check
            Optional<AgentCollection> existing = collectionRepository.findByTenantIdAndIdempotencyKey(tenantId, r.getIdempotencyKey());
            if (existing.isPresent()) {
                AgentCollection c = existing.get();
                receipts.add(AgentDtos.CollectionReceiptResponse.builder()
                        .idempotencyKey(c.getIdempotencyKey())
                        .receiptNumber(c.getReceiptNumber())
                        .status("ALREADY_SYNCED")
                        .amountPaise(c.getAmountPaise())
                        .paymentMode(c.getPaymentMode())
                        .collectedAt(c.getCollectedAt())
                        .build());
                continue;
            }

            // 2. Generate permanent receipt number
            String receiptNumber = "RCP-AGT-" + LocalDate.now().getYear() + "-" + (System.currentTimeMillis() % 1000000);

            // 3. Process business action based on collection type
            if ("SCHEME_INSTALMENT".equalsIgnoreCase(r.getCollectionType()) && r.getEnrolmentId() != null) {
                try {
                    SchemeDtos.RecordPaymentRequest payReq = SchemeDtos.RecordPaymentRequest.builder()
                            .instalmentNumber(r.getInstalmentNumber() != null ? r.getInstalmentNumber() : 1)
                            .amountPaise(r.getAmountPaise())
                            .metalRatePaisePerGram(r.getRatePaisePerGram() != null ? r.getRatePaisePerGram() : 685000L)
                            .paymentMode(r.getPaymentMode())
                            .referenceId(receiptNumber)
                            .build();
                    schemeService.recordPayment(r.getEnrolmentId(), payReq, agent.getId(), "AGENT");
                } catch (Exception e) {
                    log.warn("Scheme instalment record error in agent sync: {}", e.getMessage());
                }
            } else if ("DIGI_GOLD_TOPUP".equalsIgnoreCase(r.getCollectionType())) {
                try {
                    // Credit digital gold wallet directly
                    DigiGoldDtos.DigiQuoteRequest quoteReq = DigiGoldDtos.DigiQuoteRequest.builder()
                            .metal("GOLD")
                            .amountPaise(r.getAmountPaise())
                            .quoteType("BUY")
                            .build();
                    DigiGoldDtos.DigiQuoteResponse quote = digiGoldService.getQuote(tenantId, quoteReq);
                    digiGoldService.acceptDisclaimer(tenantId, r.getCustomerId());
                    digiGoldService.buyMetal(tenantId, r.getCustomerId(), DigiGoldDtos.BuyDigiMetalRequest.builder()
                            .quoteId(quote.getQuoteId())
                            .build());
                } catch (Exception e) {
                    log.warn("Digi gold credit error in agent sync: {}", e.getMessage());
                }
            }

            // 4. Update Agent cash-in-hand if CASH
            if ("CASH".equalsIgnoreCase(r.getPaymentMode())) {
                agent.setCashInHandPaise(agent.getCashInHandPaise() + r.getAmountPaise());
            }

            // 5. Persist collection record
            AgentCollection col = AgentCollection.builder()
                    .tenantId(tenantId)
                    .agentId(agent.getId())
                    .customerId(r.getCustomerId())
                    .idempotencyKey(r.getIdempotencyKey())
                    .collectionType(r.getCollectionType())
                    .enrolmentId(r.getEnrolmentId())
                    .instalmentNumber(r.getInstalmentNumber())
                    .paymentMode(r.getPaymentMode())
                    .amountPaise(r.getAmountPaise())
                    .metalGrams(r.getMetalGrams())
                    .ratePaisePerGram(r.getRatePaisePerGram())
                    .receiptNumber(receiptNumber)
                    .latitude(r.getLatitude())
                    .longitude(r.getLongitude())
                    .chequeNumber(r.getChequeNumber())
                    .chequeBank(r.getChequeBank())
                    .collectedAt(r.getCollectedAt() != null ? r.getCollectedAt() : OffsetDateTime.now())
                    .syncedAt(OffsetDateTime.now())
                    .build();
            collectionRepository.save(col);

            receipts.add(AgentDtos.CollectionReceiptResponse.builder()
                    .idempotencyKey(col.getIdempotencyKey())
                    .receiptNumber(receiptNumber)
                    .status("SYNCED")
                    .amountPaise(col.getAmountPaise())
                    .paymentMode(col.getPaymentMode())
                    .collectedAt(col.getCollectedAt())
                    .build());
        }

        agentProfileRepository.save(agent);

        return AgentDtos.BatchCollectionSyncResponse.builder()
                .processedCount(receipts.size())
                .receipts(receipts)
                .build();
    }

    @Transactional
    public void recordVisit(UUID tenantId, UUID agentId, AgentDtos.RecordVisitRequest req) {
        AgentCollectionVisit visit = AgentCollectionVisit.builder()
                .tenantId(tenantId)
                .agentId(agentId)
                .customerId(req.getCustomerId())
                .visitStatus(req.getVisitStatus().toUpperCase())
                .promiseDate(req.getPromiseDate())
                .remarks(req.getRemarks())
                .latitude(req.getLatitude())
                .longitude(req.getLongitude())
                .build();
        visitRepository.save(visit);
    }

    @Transactional(readOnly = true)
    public AgentDtos.AgentDailySummaryResponse getDailySummary(UUID tenantId, UUID agentId) {
        AgentProfile agent = agentProfileRepository.findByTenantIdAndId(tenantId, agentId)
                .orElseThrow(() -> new IllegalArgumentException("Agent not found"));

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime startOfDay = now.toLocalDate().atStartOfDay(now.getOffset()).toOffsetDateTime();
        OffsetDateTime endOfDay = startOfDay.plusDays(1);

        List<AgentCollection> todayCollections = collectionRepository
                .findByTenantIdAndAgentIdAndCollectedAtBetweenOrderByCollectedAtDesc(tenantId, agentId, startOfDay, endOfDay);

        long cash = 0L;
        long upi = 0L;
        long cheque = 0L;

        for (AgentCollection c : todayCollections) {
            switch (c.getPaymentMode().toUpperCase()) {
                case "CASH" -> cash += c.getAmountPaise();
                case "UPI_QR", "UPI" -> upi += c.getAmountPaise();
                case "CHEQUE" -> cheque += c.getAmountPaise();
            }
        }

        Optional<AgentCashHandover> handover = handoverRepository
                .findByTenantIdAndAgentIdAndHandoverDate(tenantId, agentId, LocalDate.now());

        String handoverStatus = handover.map(AgentCashHandover::getStatus).orElse("NOT_SUBMITTED");

        return AgentDtos.AgentDailySummaryResponse.builder()
                .agentId(agent.getId())
                .agentName("Field Collection Officer")
                .assignedArea(agent.getAssignedArea())
                .totalCashPaise(cash)
                .totalUpiPaise(upi)
                .totalChequePaise(cheque)
                .totalCollectedPaise(cash + upi + cheque)
                .collectionsCount(todayCollections.size())
                .cashInHandPaise(agent.getCashInHandPaise())
                .dailyTargetPaise(agent.getDailyTargetPaise())
                .handoverStatus(handoverStatus)
                .build();
    }

    @Transactional
    public AgentDtos.HandoverDetailsResponse submitHandover(
            UUID tenantId, UUID agentId, AgentDtos.SubmitHandoverRequest req
    ) {
        AgentProfile agent = agentProfileRepository.findByTenantIdAndId(tenantId, agentId)
                .orElseThrow(() -> new IllegalArgumentException("Agent not found"));

        AgentDtos.AgentDailySummaryResponse summary = getDailySummary(tenantId, agentId);

        long variance = summary.getTotalCashPaise() - req.getCashHandedOverPaise();

        AgentCashHandover handover = AgentCashHandover.builder()
                .tenantId(tenantId)
                .agentId(agentId)
                .handoverDate(LocalDate.now())
                .totalCollectedCashPaise(summary.getTotalCashPaise())
                .totalCollectedUpiPaise(summary.getTotalUpiPaise())
                .totalCollectedChequePaise(summary.getTotalChequePaise())
                .cashHandedOverPaise(req.getCashHandedOverPaise())
                .variancePaise(variance)
                .status("PENDING")
                .remarks(req.getRemarks())
                .build();
        handover = handoverRepository.save(handover);

        // Link pending collections
        List<AgentCollection> pending = collectionRepository.findByTenantIdAndAgentIdAndHandoverIdIsNull(tenantId, agentId);
        for (AgentCollection c : pending) {
            c.setHandoverId(handover.getId());
            collectionRepository.save(c);
        }

        return mapToHandoverResponse(handover);
    }

    // --- Admin Handover Reviews ---

    @Transactional(readOnly = true)
    public Page<AgentDtos.HandoverDetailsResponse> getHandovers(UUID tenantId, String status, Pageable pageable) {
        Page<AgentCashHandover> page = (status != null && !status.equalsIgnoreCase("ALL"))
                ? handoverRepository.findByTenantIdAndStatusOrderByCreatedAtDesc(tenantId, status.toUpperCase(), pageable)
                : handoverRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        return page.map(this::mapToHandoverResponse);
    }

    @Transactional
    public AgentDtos.HandoverDetailsResponse reviewHandover(
            UUID tenantId, UUID handoverId, AgentDtos.ReviewHandoverRequest req, UUID cashierId
    ) {
        AgentCashHandover handover = handoverRepository.findById(handoverId)
                .orElseThrow(() -> new IllegalArgumentException("Handover not found"));
        if (!handover.getTenantId().equals(tenantId)) {
            throw new IllegalArgumentException("Handover access forbidden");
        }

        String action = req.getAction().toUpperCase();
        if ("APPROVE".equals(action)) {
            handover.setStatus("APPROVED");
            // Reset agent's cash in hand balance
            final long handedOverAmount = handover.getCashHandedOverPaise();
            agentProfileRepository.findByTenantIdAndId(tenantId, handover.getAgentId()).ifPresent(agent -> {
                agent.setCashInHandPaise(Math.max(0, agent.getCashInHandPaise() - handedOverAmount));
                agentProfileRepository.save(agent);
            });
        } else {
            handover.setStatus("DISPUTED");
        }

        handover.setCashierId(cashierId);
        handover.setApprovedAt(OffsetDateTime.now());
        if (req.getRemarks() != null) handover.setRemarks(req.getRemarks());
        handover = handoverRepository.save(handover);
        return mapToHandoverResponse(handover);
    }

    private AgentDtos.HandoverDetailsResponse mapToHandoverResponse(AgentCashHandover h) {
        return AgentDtos.HandoverDetailsResponse.builder()
                .id(h.getId())
                .agentId(h.getAgentId())
                .agentName("Collection Officer")
                .handoverDate(h.getHandoverDate())
                .totalCollectedCashPaise(h.getTotalCollectedCashPaise())
                .totalCollectedUpiPaise(h.getTotalCollectedUpiPaise())
                .totalCollectedChequePaise(h.getTotalCollectedChequePaise())
                .cashHandedOverPaise(h.getCashHandedOverPaise())
                .variancePaise(h.getVariancePaise())
                .status(h.getStatus())
                .cashierId(h.getCashierId())
                .approvedAt(h.getApprovedAt())
                .remarks(h.getRemarks())
                .createdAt(h.getCreatedAt())
                .build();
    }
}

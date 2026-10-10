package com.aurum.agent;

import com.aurum.agent.api.AgentDtos;
import com.aurum.agent.domain.AgentCashHandover;
import com.aurum.agent.domain.AgentCustomerAssignment;
import com.aurum.agent.domain.AgentProfile;
import com.aurum.agent.repo.AgentCashHandoverRepository;
import com.aurum.agent.repo.AgentCollectionRepository;
import com.aurum.agent.repo.AgentCustomerAssignmentRepository;
import com.aurum.agent.service.AgentCollectionService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.scheme.domain.SchemePlan;
import com.aurum.scheme.repo.SchemePlanRepository;
import com.aurum.scheme.service.SchemeService;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
public class AgentCollectionIntegrationTest {

    @Autowired
    private AgentCollectionService agentService;

    @Autowired
    private AgentCustomerAssignmentRepository assignmentRepository;

    @Autowired
    private AgentCollectionRepository collectionRepository;

    @Autowired
    private AgentCashHandoverRepository handoverRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private SchemePlanRepository planRepository;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private com.aurum.staff.repo.StaffProfileRepository staffProfileRepository;

    @Autowired
    private com.aurum.agent.repo.AgentProfileRepository agentProfileRepository;

    private UUID tenantId;
    private UUID staffId;
    private UUID customerId;
    private AgentProfile agent;

    @BeforeEach
    void setUp() {
        Tenant tenant = tenantRepository.findByCode("demo-jewellers")
                .orElseGet(() -> tenantRepository.save(Tenant.builder()
                        .name("Demo Jewellers")
                        .code("demo-jewellers")
                        .status("ACTIVE")
                        .build()));
        tenantId = tenant.getId();
        TenantContext.setTenantId(tenantId);

        com.aurum.staff.domain.StaffProfile staff = staffProfileRepository.findByTenantIdAndCode(tenantId, "STAFF-AGT-01")
                .orElseGet(() -> staffProfileRepository.save(com.aurum.staff.domain.StaffProfile.builder()
                        .tenantId(tenantId)
                        .code("STAFF-AGT-01")
                        .name("Manoj Kumar")
                        .phone("9840188888")
                        .passwordHash("hashed")
                        .status("ACTIVE")
                        .build()));
        staffId = staff.getId();
        agent = agentService.getOrCreateAgentProfile(tenantId, staffId);
        agent.setCashInHandPaise(0L);
        agent = agentProfileRepository.save(agent);

        Customer customer = customerRepository.save(Customer.builder()
                .tenantId(tenantId)
                .customerCode("CUST-" + UUID.randomUUID().toString().substring(0, 8))
                .name("Kavitha Ramesh")
                .phone("9" + (System.currentTimeMillis() % 1000000000L))
                .addressLine1("12 Gandhi Road, T Nagar")
                .referralCode("AURUM-" + UUID.randomUUID().toString().substring(0, 6))
                .build());
        customerId = customer.getId();

        // Clear previous test run state for clean isolation
        collectionRepository.deleteAll();
        assignmentRepository.deleteAll();
        handoverRepository.deleteAll();

        // Assign customer to agent route
        assignmentRepository.save(AgentCustomerAssignment.builder()
                .tenantId(tenantId)
                .agentId(agent.getId())
                .customerId(customerId)
                .routeOrder(1)
                .preferredTimeSlot("Morning 10 AM")
                .active(true)
                .build());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Should fetch today's assigned route with customer details")
    void testGetTodayRoute() {
        List<AgentDtos.DueCustomerItem> route = agentService.getTodayRoute(tenantId, agent.getId());
        assertThat(route).isNotEmpty();
        AgentDtos.DueCustomerItem item = route.stream()
                .filter(r -> r.getCustomerId().equals(customerId))
                .findFirst()
                .orElse(null);
        assertThat(item).isNotNull();
        assertThat(item.getCustomerName()).isEqualTo("Kavitha Ramesh");
    }

    @Test
    @DisplayName("Should batch sync offline collections with idempotency key and prevent double posting")
    void testBatchSyncWithIdempotency() {
        String idempotencyKey = "OFFLINE-BATCH-" + UUID.randomUUID();

        AgentDtos.RecordCollectionRequest colReq = AgentDtos.RecordCollectionRequest.builder()
                .idempotencyKey(idempotencyKey)
                .collectionType("SCHEME_INSTALMENT")
                .customerId(customerId)
                .instalmentNumber(1)
                .paymentMode("CASH")
                .amountPaise(500000L) // ₹5,000
                .build();

        AgentDtos.BatchCollectionSyncRequest batchReq = AgentDtos.BatchCollectionSyncRequest.builder()
                .collections(List.of(colReq))
                .build();

        // First sync -> SYNCED
        AgentDtos.BatchCollectionSyncResponse resp1 = agentService.syncCollections(tenantId, agent.getId(), batchReq);
        assertThat(resp1.getProcessedCount()).isEqualTo(1);
        assertThat(resp1.getReceipts().get(0).getStatus()).isEqualTo("SYNCED");
        assertThat(resp1.getReceipts().get(0).getReceiptNumber()).startsWith("RCP-AGT-");

        // Second sync with identical key -> ALREADY_SYNCED (Idempotent)
        AgentDtos.BatchCollectionSyncResponse resp2 = agentService.syncCollections(tenantId, agent.getId(), batchReq);
        assertThat(resp2.getProcessedCount()).isEqualTo(1);
        assertThat(resp2.getReceipts().get(0).getStatus()).isEqualTo("ALREADY_SYNCED");
        assertThat(resp2.getReceipts().get(0).getReceiptNumber()).isEqualTo(resp1.getReceipts().get(0).getReceiptNumber());

        // Verify Daily Summary
        AgentDtos.AgentDailySummaryResponse summary = agentService.getDailySummary(tenantId, agent.getId());
        assertThat(summary.getTotalCashPaise()).isEqualTo(500000L);
        assertThat(summary.getCashInHandPaise()).isEqualTo(500000L);
    }

    @Test
    @DisplayName("Should submit daily cash handover and allow cashier approval")
    void testDailyHandoverSettlement() {
        // Collect cash
        String key = "OFFLINE-KEY-" + UUID.randomUUID();
        agentService.syncCollections(tenantId, agent.getId(), AgentDtos.BatchCollectionSyncRequest.builder()
                .collections(List.of(AgentDtos.RecordCollectionRequest.builder()
                        .idempotencyKey(key)
                        .collectionType("SCHEME_INSTALMENT")
                        .customerId(customerId)
                        .paymentMode("CASH")
                        .amountPaise(300000L) // ₹3,000
                        .build()))
                .build());

        // Submit handover
        AgentDtos.SubmitHandoverRequest handoverReq = AgentDtos.SubmitHandoverRequest.builder()
                .cashHandedOverPaise(300000L)
                .remarks("Collected at T Nagar route")
                .build();

        AgentDtos.HandoverDetailsResponse handover = agentService.submitHandover(tenantId, agent.getId(), handoverReq);
        assertThat(handover.getStatus()).isEqualTo("PENDING");
        assertThat(handover.getVariancePaise()).isEqualTo(0L);

        // Cashier approves handover
        AgentDtos.ReviewHandoverRequest reviewReq = AgentDtos.ReviewHandoverRequest.builder()
                .action("APPROVE")
                .remarks("Cash verified at counter")
                .build();

        UUID cashierId = staffId;
        AgentDtos.HandoverDetailsResponse approved = agentService.reviewHandover(tenantId, handover.getId(), reviewReq, cashierId);
        assertThat(approved.getStatus()).isEqualTo("APPROVED");

        // Verify agent's cash-in-hand is relieved
        AgentDtos.AgentDailySummaryResponse postSummary = agentService.getDailySummary(tenantId, agent.getId());
        assertThat(postSummary.getCashInHandPaise()).isEqualTo(0L);
    }
}

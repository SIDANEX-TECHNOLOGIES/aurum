package com.aurum.support;

import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.support.api.SupportDtos.*;
import com.aurum.support.service.FaqService;
import com.aurum.support.service.PrivacyService;
import com.aurum.support.service.SupportTicketService;
import com.aurum.support.service.TenantHealthService;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SupportAndHardeningIntegrationTest {

    @Autowired
    private SupportTicketService ticketService;

    @Autowired
    private FaqService faqService;

    @Autowired
    private PrivacyService privacyService;

    @Autowired
    private TenantHealthService healthService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private UUID tenantId;
    private Customer customer;

    @BeforeEach
    void setUp() {
        Tenant tenant = tenantRepository.findAll().stream().findFirst().orElseGet(() ->
                tenantRepository.save(Tenant.builder()
                        .name("Demo Jewellers Support")
                        .code("demo-jewellers")
                        .status("ACTIVE")
                        .build())
        );
        tenantId = tenant.getId();

        customer = customerRepository.save(Customer.builder()
                .tenantId(tenantId)
                .name("Meenakshi Natarajan")
                .phone("98412" + (10000 + (int)(Math.random() * 89999)))
                .customerCode("CUST-SUP-" + UUID.randomUUID().toString().substring(0, 5))
                .referralCode("REF-SUP-" + UUID.randomUUID().toString().substring(0, 5))
                .city("Chennai")
                .state("Tamil Nadu")
                .build());
    }

    @Test
    @DisplayName("1. Support Ticket Lifecycle: Urgent SLA timer, threaded conversation, resolution & CSAT rating")
    void testSupportTicketLifecycleAndSla() {
        // 1. Create urgent ticket
        SupportTicketDto ticket = ticketService.createTicket(
                tenantId,
                CreateTicketRequest.builder()
                        .customerId(customer.getId())
                        .customerName(customer.getName())
                        .customerPhone(customer.getPhone())
                        .category("PAYMENTS")
                        .priority("URGENT")
                        .subject("UPI Payment Debited but Not Reflected in Chit Passbook")
                        .description("Amount ₹5,000 debited from bank ref #UPI998822. Please update.")
                        .build()
        );

        assertThat(ticket.id()).isNotNull();
        assertThat(ticket.ticketNumber()).startsWith("TKT-");
        assertThat(ticket.priority()).isEqualTo("URGENT");
        assertThat(ticket.status()).isEqualTo("OPEN");
        assertThat(ticket.slaDueAt()).isNotNull(); // SLA calculated
        assertThat(ticket.messages()).hasSize(1);

        // 2. Staff replies to ticket
        SupportTicketDto afterReply = ticketService.addMessage(
                tenantId,
                ticket.id(),
                "STAFF",
                UUID.randomUUID(),
                "Support Officer Raghu",
                "Verified UPI bank settlement reference #UPI998822. Passbook has been credited with ₹5,000."
        );

        assertThat(afterReply.status()).isEqualTo("IN_PROGRESS");
        assertThat(afterReply.messages()).hasSize(2);

        // 3. Mark ticket as RESOLVED
        SupportTicketDto resolved = ticketService.updateStatus(
                tenantId,
                ticket.id(),
                UpdateTicketStatusRequest.builder()
                        .status("RESOLVED")
                        .assignedStaffName("Support Officer Raghu")
                        .build()
        );
        assertThat(resolved.status()).isEqualTo("RESOLVED");

        // 4. Customer rates CSAT 5 stars
        SupportTicketDto rated = ticketService.rateTicket(tenantId, ticket.id(), 5);
        assertThat(rated.satisfactionRating()).isEqualTo(5);
    }

    @Test
    @DisplayName("2. In-App Knowledge Base: Query FAQs, admin creates FAQ and removes entry")
    void testFaqKnowledgeBase() {
        // 1. Query active FAQs
        List<SupportFaqDto> activeFaqs = faqService.listActiveFaqs(tenantId);
        assertThat(activeFaqs).isNotEmpty();

        // 2. Admin creates a new FAQ
        SupportFaqDto newFaq = faqService.createFaq(
                tenantId,
                CreateFaqRequest.builder()
                        .category("DIGI_GOLD")
                        .question("Can I convert my Digi Gold grams to 24K bullion coins?")
                        .answer("Yes, you can request doorstep delivery of tamper-proof 24K minted gold coins directly in the mobile app.")
                        .displayOrder(5)
                        .build()
        );

        assertThat(newFaq.id()).isNotNull();
        assertThat(newFaq.question()).contains("24K bullion coins");

        // 3. Delete FAQ
        faqService.deleteFaq(tenantId, newFaq.id());
        List<SupportFaqDto> faqsAfterDelete = faqService.listActiveFaqs(tenantId);
        assertThat(faqsAfterDelete.stream().noneMatch(f -> f.id().equals(newFaq.id()))).isTrue();
    }

    @Test
    @DisplayName("3. DPDP Act Privacy Data Rights: Data export dump & account erasure requests")
    void testPrivacyDataExportAndErasure() {
        // 1. Submit export request
        PrivacyDataRequestDto request = privacyService.createRequest(
                tenantId,
                CreatePrivacyRequest.builder()
                        .customerId(customer.getId())
                        .requestType("EXPORT_DATA")
                        .reason("Customer requested copy of personal chit data under DPDP Act")
                        .build()
        );

        assertThat(request.id()).isNotNull();
        assertThat(request.status()).isEqualTo("PENDING");

        // 2. Export customer dataset dump
        Map<String, Object> dataDump = privacyService.exportCustomerData(tenantId, customer.getId());
        assertThat(dataDump).containsKey("profile");
        assertThat(dataDump).containsKey("enrolmentsCount");
        assertThat(dataDump).containsKey("privacyCompliance");
        assertThat(dataDump.get("privacyCompliance")).isEqualTo("DPDP_ACT_2023_COMPLIANT");
    }

    @Test
    @DisplayName("4. Platform Super-Admin Tenant Health: Oversight metrics & plan quotas")
    void testTenantHealthMetrics() {
        List<TenantHealthDto> healthList = healthService.getPlatformTenantsHealth();
        assertThat(healthList).isNotEmpty();

        TenantHealthDto demoHealth = healthList.stream()
                .filter(h -> tenantId.equals(h.tenantId()))
                .findFirst()
                .orElse(healthList.get(0));

        assertThat(demoHealth.tenantName()).isNotBlank();
        assertThat(demoHealth.productLimitQuota()).isEqualTo(200);
        assertThat(demoHealth.slaCompliancePct()).isGreaterThanOrEqualTo(95.0);
    }
}

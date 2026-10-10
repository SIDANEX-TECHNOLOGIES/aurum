package com.aurum.scheme.api;

import com.aurum.auth.service.JwtService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.api.CustomerDtos.CreateCustomerRequest;
import com.aurum.customer.api.CustomerDtos.CustomerResponse;
import com.aurum.customer.service.CustomerService;
import com.aurum.scheme.api.SchemeDtos.*;
import com.aurum.scheme.service.SchemeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SchemeEngineIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final UUID tenantA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final UUID tenantB = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private final UUID staffId = UUID.fromString("10000000-0000-0000-0000-000000000001");

    private static final AtomicLong counter = new AtomicLong(System.currentTimeMillis() % 100000000L);

    private String nextPhone() {
        return "9" + String.format("%09d", counter.incrementAndGet());
    }

    private String nextCode() {
        return "PLAN-" + counter.incrementAndGet();
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldCreatePlanAndPreviewSchedule() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("ADMIN"), List.of("SCHEME_MANAGE"));
        String planCode = nextCode();

        CreateSchemePlanRequest createReq = CreateSchemePlanRequest.builder()
                .name("Akshaya Gold 11M")
                .code(planCode)
                .planType("AMOUNT_FIXED")
                .metal("GOLD")
                .durationMonths(11)
                .instalmentAmountPaise(300000L) // ₹3,000
                .dueDayRule("JOIN_DATE_ANNIVERSARY")
                .graceDays(7)
                .bonusRule("JEWELLER_PAYS_LAST_INSTALMENT")
                .bonusValue(300000L)
                .maturityBenefitType("VOUCHER")
                .build();

        // 1. Create Plan via API
        String res = mockMvc.perform(post("/api/v1/schemes/plans")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value(planCode))
                .andReturn().getResponse().getContentAsString();

        SchemePlanResponse plan = objectMapper.readTree(res).path("data").traverse(objectMapper).readValueAs(SchemePlanResponse.class);

        // 2. Preview Schedule
        mockMvc.perform(get("/api/v1/schemes/plans/" + plan.getId() + "/preview-schedule")
                        .header("Authorization", "Bearer " + token)
                        .param("startDate", LocalDate.of(2026, 2, 1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalInstalments").value(11))
                .andExpect(jsonPath("$.data.totalCommitmentPaise").value(3300000))
                .andExpect(jsonPath("$.data.estimatedBonusPaise").value(300000))
                .andExpect(jsonPath("$.data.schedules.length()").value(11));
    }

    @Test
    void shouldEnrolCustomerRecordPaymentAndDownloadPassbookPdf() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("ADMIN"), List.of("SCHEME_MANAGE"));

        // 1. Create Customer
        TenantContext.setTenant(tenantA, "demo-jewellers");
        CustomerResponse customer = customerService.createCustomer(CreateCustomerRequest.builder()
                .name("Radha Krishna")
                .phone(nextPhone())
                .build(), staffId, "STAFF");

        // 2. Create Weight Accumulation Plan
        String planCode = nextCode();
        SchemePlanResponse plan = schemeService.createSchemePlan(CreateSchemePlanRequest.builder()
                .name("Swarna Sampada Weight")
                .code(planCode)
                .planType("WEIGHT_ACCUMULATION")
                .metal("GOLD")
                .durationMonths(1) // 1 month for instant maturity test
                .minAmountPaise(100000L)
                .dueDayRule("JOIN_DATE_ANNIVERSARY")
                .graceDays(5)
                .bonusRule("NONE")
                .build());

        // 3. Enrol customer via API
        EnrolSchemeRequest enrolReq = EnrolSchemeRequest.builder()
                .schemePlanId(plan.getId())
                .customerId(customer.getId())
                .monthlyCommitmentPaise(700000L) // ₹7,000 commitment
                .startDate(LocalDate.now())
                .build();

        String enrolRes = mockMvc.perform(post("/api/v1/schemes/enrolments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(enrolReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.enrolmentNumber").exists())
                .andReturn().getResponse().getContentAsString();

        SchemeEnrolmentResponse enrolment = objectMapper.readTree(enrolRes).path("data").traverse(objectMapper).readValueAs(SchemeEnrolmentResponse.class);

        // 4. Record Instalment 1 Payment with Rate ₹7,000/g (700000 paise/g)
        RecordPaymentRequest payReq = RecordPaymentRequest.builder()
                .instalmentNumber(1)
                .amountPaise(700000L) // ₹7,000 -> 1.000 gram
                .metalRatePaisePerGram(700000L)
                .paymentMode("UPI")
                .referenceId("UPI-TXN-" + System.currentTimeMillis())
                .build();

        mockMvc.perform(post("/api/v1/schemes/enrolments/" + enrolment.getId() + "/payments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enrolment.status").value("MATURED"))
                .andExpect(jsonPath("$.data.totalPaidPaise").value(700000))
                .andExpect(jsonPath("$.data.totalWeightGrams").value(1.0));

        // 5. Download Passbook PDF
        byte[] pdfBytes = mockMvc.perform(get("/api/v1/schemes/enrolments/" + enrolment.getId() + "/statement/pdf")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(pdfBytes).isNotEmpty();
        String pdfHeader = new String(pdfBytes, 0, 5);
        assertThat(pdfHeader).isEqualTo("%PDF-");
    }

    @Test
    void shouldEnforceAppendOnlyLedgerTriggerAgainstDirectModification() {
        TenantContext.setTenant(tenantA, "demo-jewellers");

        CustomerResponse customer = customerService.createCustomer(CreateCustomerRequest.builder()
                .name("Devaki Amma")
                .phone(nextPhone())
                .build(), staffId, "STAFF");

        SchemePlanResponse plan = schemeService.createSchemePlan(CreateSchemePlanRequest.builder()
                .name("Secure Chit")
                .code(nextCode())
                .planType("AMOUNT_FIXED")
                .metal("GOLD")
                .durationMonths(3)
                .instalmentAmountPaise(100000L)
                .build());

        SchemeEnrolmentResponse enrolment = schemeService.enrolCustomer(EnrolSchemeRequest.builder()
                .schemePlanId(plan.getId())
                .customerId(customer.getId())
                .monthlyCommitmentPaise(100000L)
                .build(), staffId, "STAFF");

        // Attempt direct UPDATE on scheme_ledger_entry - Database trigger must block it!
        assertThatThrownBy(() -> {
            jdbcTemplate.update(
                    "UPDATE scheme_ledger_entry SET amount_paise = 999999 WHERE enrolment_id = ?",
                    enrolment.getId());
        }).hasMessageContaining("scheme_ledger_entry is append-only");

        // Attempt direct DELETE on scheme_ledger_entry - Database trigger must block it!
        assertThatThrownBy(() -> {
            jdbcTemplate.update(
                    "DELETE FROM scheme_ledger_entry WHERE enrolment_id = ?",
                    enrolment.getId());
        }).hasMessageContaining("scheme_ledger_entry is append-only");
    }

    @Test
    void shouldCompleteVoucherRedemptionLifecycleEndToEnd() throws Exception {
        String staffToken = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("ADMIN"), List.of("SCHEME_MANAGE"));

        TenantContext.setTenant(tenantA, "demo-jewellers");
        CustomerResponse customer = customerService.createCustomer(CreateCustomerRequest.builder()
                .name("Karthikeyan Pillai")
                .phone(nextPhone())
                .build(), staffId, "STAFF");

        String customerToken = jwtService.generateAccessToken(tenantA, customer.getId(), "CUSTOMER", List.of("CUSTOMER"), List.of());

        // 1. Create 1-month Plan and Enrol Customer
        SchemePlanResponse plan = schemeService.createSchemePlan(CreateSchemePlanRequest.builder()
                .name("Quick 1M Gold Plan")
                .code(nextCode())
                .planType("AMOUNT_FIXED")
                .metal("GOLD")
                .durationMonths(1)
                .instalmentAmountPaise(500000L) // ₹5,000
                .bonusRule("JEWELLER_PAYS_LAST_INSTALMENT")
                .bonusValue(500000L)
                .build());

        SchemeEnrolmentResponse enrolment = schemeService.enrolCustomer(EnrolSchemeRequest.builder()
                .schemePlanId(plan.getId())
                .customerId(customer.getId())
                .monthlyCommitmentPaise(500000L)
                .build(), staffId, "STAFF");

        // 2. Pay single instalment -> Becomes MATURED + Earns ₹5,000 Bonus
        schemeService.recordPayment(enrolment.getId(), RecordPaymentRequest.builder()
                .instalmentNumber(1)
                .amountPaise(500000L)
                .paymentMode("CASH")
                .build(), staffId, "STAFF");

        // 3. Customer Requests Redemption via Self-Service API
        String redeemRes = mockMvc.perform(post("/api/v1/schemes/my-schemes/" + enrolment.getId() + "/redeem")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestRedemptionRequest("STORE_PICKUP"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.data.voucherAmountPaise").value(1000000)) // ₹5,000 paid + ₹5,000 bonus = ₹10,000
                .andReturn().getResponse().getContentAsString();

        RedemptionVoucherResponse voucher = objectMapper.readTree(redeemRes).path("data").traverse(objectMapper).readValueAs(RedemptionVoucherResponse.class);

        // 4. Staff Approves Voucher via Review Endpoint
        ReviewRedemptionRequest reviewReq = ReviewRedemptionRequest.builder()
                .status("ACTIVE")
                .build();

        mockMvc.perform(post("/api/v1/schemes/vouchers/" + voucher.getId() + "/review")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        // 5. Download QR Code PNG for Voucher
        byte[] qrBytes = mockMvc.perform(get("/api/v1/schemes/vouchers/" + voucher.getId() + "/qr")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.IMAGE_PNG_VALUE))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(qrBytes).isNotEmpty();

        // 6. Counter Staff Scans QR Token & Consumes Voucher
        ConsumeVoucherRequest consumeReq = ConsumeVoucherRequest.builder()
                .tokenOrCode(voucher.getQrVerificationToken())
                .build();

        mockMvc.perform(post("/api/v1/schemes/vouchers/consume")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consumeReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONSUMED"));

        // 7. Verify Chit Account is fully REDEEMED via API
        mockMvc.perform(get("/api/v1/schemes/enrolments/" + enrolment.getId())
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enrolment.status").value("REDEEMED"))
                .andExpect(jsonPath("$.data.ledgerEntries[*].entryType")
                        .value(org.hamcrest.Matchers.hasItems("ENROLMENT", "PAYMENT", "REDEMPTION", "CLOSURE")));
    }
}

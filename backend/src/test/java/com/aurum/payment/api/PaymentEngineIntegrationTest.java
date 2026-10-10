package com.aurum.payment.api;

import com.aurum.auth.service.JwtService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.api.CustomerDtos.CreateCustomerRequest;
import com.aurum.customer.api.CustomerDtos.CustomerResponse;
import com.aurum.customer.service.CustomerService;
import com.aurum.payment.api.PaymentDtos.*;
import com.aurum.payment.domain.PaymentTransaction;
import com.aurum.payment.repo.PaymentTransactionRepository;
import com.aurum.scheme.api.SchemeDtos.*;
import com.aurum.scheme.service.SchemeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentEngineIntegrationTest {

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
    private PaymentTransactionRepository transactionRepository;

    private final UUID tenantA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final UUID tenantB = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private final UUID staffId = UUID.fromString("10000000-0000-0000-0000-000000000001");

    private static final AtomicLong counter = new AtomicLong(System.currentTimeMillis() % 100000000L);

    private String nextPhone() {
        return "9" + String.format("%09d", counter.incrementAndGet());
    }

    private String nextCode() {
        return "PLAN-PAY-" + counter.incrementAndGet();
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldCreatePaymentOrderWithDynamicUpiQrAndDeepLinks() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("ADMIN"), List.of("STAFF_MANAGE"));

        TenantContext.setTenant(tenantA, "demo-jewellers");
        CustomerResponse customer = customerService.createCustomer(CreateCustomerRequest.builder()
                .name("Gopalakrishnan V")
                .phone(nextPhone())
                .build(), staffId, "STAFF");

        SchemePlanResponse plan = schemeService.createSchemePlan(CreateSchemePlanRequest.builder()
                .name("Test Payment Chit")
                .code(nextCode())
                .planType("AMOUNT_FIXED")
                .metal("GOLD")
                .durationMonths(11)
                .instalmentAmountPaise(500000L)
                .build());

        SchemeEnrolmentResponse enrolment = schemeService.enrolCustomer(EnrolSchemeRequest.builder()
                .schemePlanId(plan.getId())
                .customerId(customer.getId())
                .monthlyCommitmentPaise(500000L)
                .build(), staffId, "STAFF");

        CreatePaymentOrderRequest orderReq = CreatePaymentOrderRequest.builder()
                .enrolmentId(enrolment.getId())
                .amountPaise(500000L)
                .gateway("MOCK")
                .paymentMethod("UPI")
                .customerNote("Instalment 1 payment")
                .build();

        String res = mockMvc.perform(post("/api/v1/payments/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.orderId").exists())
                .andExpect(jsonPath("$.data.receiptNumber").exists())
                .andExpect(jsonPath("$.data.upiIntentUri").value(org.hamcrest.Matchers.startsWith("upi://pay?")))
                .andExpect(jsonPath("$.data.upiQrBase64").value(org.hamcrest.Matchers.startsWith("data:image/png;base64,")))
                .andExpect(jsonPath("$.data.upiDeepLinks.phonepe").exists())
                .andExpect(jsonPath("$.data.upiDeepLinks.gpay").exists())
                .andReturn().getResponse().getContentAsString();

        PaymentOrderResponse order = objectMapper.readTree(res).path("data").traverse(objectMapper).readValueAs(PaymentOrderResponse.class);
        assertThat(order.getAmountPaise()).isEqualTo(500000L);
        assertThat(order.getStatus()).isEqualTo("PENDING");
    }

    @Test
    void shouldVerifyPaymentAndUpdateChitScheduleAndLedger() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("ADMIN"), List.of("STAFF_MANAGE"));

        TenantContext.setTenant(tenantA, "demo-jewellers");
        CustomerResponse customer = customerService.createCustomer(CreateCustomerRequest.builder()
                .name("Anandhi Ramesh")
                .phone(nextPhone())
                .build(), staffId, "STAFF");

        SchemePlanResponse plan = schemeService.createSchemePlan(CreateSchemePlanRequest.builder()
                .name("Chit Auto Ledger Plan")
                .code(nextCode())
                .planType("AMOUNT_FIXED")
                .metal("GOLD")
                .durationMonths(11)
                .instalmentAmountPaise(400000L)
                .build());

        SchemeEnrolmentResponse enrolment = schemeService.enrolCustomer(EnrolSchemeRequest.builder()
                .schemePlanId(plan.getId())
                .customerId(customer.getId())
                .monthlyCommitmentPaise(400000L)
                .build(), staffId, "STAFF");

        // 1. Create Order
        CreatePaymentOrderRequest orderReq = CreatePaymentOrderRequest.builder()
                .enrolmentId(enrolment.getId())
                .instalmentNumber(1)
                .amountPaise(400000L)
                .gateway("MOCK")
                .paymentMethod("UPI")
                .build();

        String orderRes = mockMvc.perform(post("/api/v1/payments/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        PaymentOrderResponse order = objectMapper.readTree(orderRes).path("data").traverse(objectMapper).readValueAs(PaymentOrderResponse.class);

        // 2. Verify Payment
        VerifyPaymentRequest verifyReq = VerifyPaymentRequest.builder()
                .orderId(order.getOrderId())
                .gatewayPaymentId("pay_mock_12345")
                .upiRrn("RRN987654321")
                .build();

        mockMvc.perform(post("/api/v1/payments/verify")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.upiRrn").value("RRN987654321"));

        // 3. Verify Chit Passbook & Append-Only Ledger is updated!
        mockMvc.perform(get("/api/v1/schemes/enrolments/" + enrolment.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPaidPaise").value(400000))
                .andExpect(jsonPath("$.data.schedules[0].status").value("PAID"))
                .andExpect(jsonPath("$.data.ledgerEntries[*].entryType")
                        .value(org.hamcrest.Matchers.hasItems("ENROLMENT", "PAYMENT")));
    }

    @Test
    void shouldEnforceIdempotencyOnOrderCreation() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("ADMIN"), List.of("STAFF_MANAGE"));
        String idemKey = "IDEM-" + UUID.randomUUID();

        CreatePaymentOrderRequest req = CreatePaymentOrderRequest.builder()
                .amountPaise(100000L)
                .gateway("MOCK")
                .paymentMethod("UPI")
                .idempotencyKey(idemKey)
                .build();

        String res1 = mockMvc.perform(post("/api/v1/payments/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        PaymentOrderResponse order1 = objectMapper.readTree(res1).path("data").traverse(objectMapper).readValueAs(PaymentOrderResponse.class);

        // Same request with same idempotencyKey
        String res2 = mockMvc.perform(post("/api/v1/payments/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        PaymentOrderResponse order2 = objectMapper.readTree(res2).path("data").traverse(objectMapper).readValueAs(PaymentOrderResponse.class);

        assertThat(order1.getTransactionId()).isEqualTo(order2.getTransactionId());
        assertThat(order1.getOrderId()).isEqualTo(order2.getOrderId());
        assertThat(order1.getReceiptNumber()).isEqualTo(order2.getReceiptNumber());
    }

    @Test
    void shouldIngestPublicWebhookAndCompletePayment() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("ADMIN"), List.of("STAFF_MANAGE"));

        CreatePaymentOrderRequest req = CreatePaymentOrderRequest.builder()
                .amountPaise(300000L)
                .gateway("MOCK")
                .paymentMethod("UPI")
                .build();

        String orderRes = mockMvc.perform(post("/api/v1/payments/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        PaymentOrderResponse order = objectMapper.readTree(orderRes).path("data").traverse(objectMapper).readValueAs(PaymentOrderResponse.class);

        // Call public webhook endpoint (No auth token needed!)
        String webhookBody = "{\"orderId\":\"" + order.getOrderId() + "\",\"status\":\"SUCCESS\",\"paymentId\":\"rzp_webhook_999\",\"rrn\":\"999111222\"}";

        mockMvc.perform(post("/api/v1/public/payments/webhooks/MOCK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.gatewayPaymentId").value("rzp_webhook_999"));
    }

    @Test
    void shouldGenerateEscPosThermalReceiptAndPdfDocument() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("ADMIN"), List.of("STAFF_MANAGE"));

        CreatePaymentOrderRequest req = CreatePaymentOrderRequest.builder()
                .amountPaise(500000L)
                .gateway("MOCK")
                .paymentMethod("UPI")
                .build();

        String orderRes = mockMvc.perform(post("/api/v1/payments/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        PaymentOrderResponse order = objectMapper.readTree(orderRes).path("data").traverse(objectMapper).readValueAs(PaymentOrderResponse.class);

        // Verify payment
        mockMvc.perform(post("/api/v1/payments/verify")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyPaymentRequest(order.getOrderId(), "pay_1", null, null, null))))
                .andExpect(status().isOk());

        // 1. Thermal ESC/POS Receipt Endpoint
        mockMvc.perform(get("/api/v1/payments/transactions/" + order.getTransactionId() + "/receipt/thermal")
                        .header("Authorization", "Bearer " + token)
                        .param("paperWidthMm", "58"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.receiptNumber").value(order.getReceiptNumber()))
                .andExpect(jsonPath("$.data.escposBase64").exists())
                .andExpect(jsonPath("$.data.printableText").value(org.hamcrest.Matchers.containsString("OFFICIAL INSTALMENT RECEIPT")));

        // 2. PDF Tax Receipt Endpoint
        byte[] pdfBytes = mockMvc.perform(get("/api/v1/payments/transactions/" + order.getTransactionId() + "/receipt/pdf")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(pdfBytes).isNotEmpty();
        assertThat(new String(pdfBytes, 0, 5)).isEqualTo("%PDF-");
    }
}

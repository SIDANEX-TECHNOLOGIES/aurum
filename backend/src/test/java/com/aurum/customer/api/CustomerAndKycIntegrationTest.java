package com.aurum.customer.api;

import com.aurum.auth.service.JwtService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.api.CustomerDtos.*;
import com.aurum.customer.domain.CustomerKyc;
import com.aurum.customer.repo.CustomerKycRepository;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.customer.service.CustomerService;
import com.aurum.customer.service.KycService;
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
class CustomerAndKycIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private KycService kycService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CustomerKycRepository kycRepository;

    private final UUID tenantA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final UUID tenantB = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private final UUID staffId = UUID.fromString("10000000-0000-0000-0000-000000000001");

    private static final AtomicLong phoneCounter = new AtomicLong(System.currentTimeMillis() % 100000000L);

    private String nextPhone() {
        return "9" + String.format("%09d", phoneCounter.incrementAndGet());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldCreateCustomerWithReferralAndTimelineEvent() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("OWNER"), List.of("STAFF_MANAGE"));
        String phone = nextPhone();

        CreateCustomerRequest request = CreateCustomerRequest.builder()
                .name("Meenakshi Sundaram")
                .phone(phone)
                .email("meenakshi@example.com")
                .dob(LocalDate.of(1990, 4, 20))
                .city("Madurai")
                .nomineeName("Sundaram K.")
                .nomineeRelationship("FATHER")
                .build();

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.customerCode").isNotEmpty())
                .andExpect(jsonPath("$.data.referralCode").isNotEmpty())
                .andExpect(jsonPath("$.data.name").value("Meenakshi Sundaram"))
                .andExpect(jsonPath("$.data.phone").value(phone))
                .andExpect(jsonPath("$.data.kycStatus").value("PENDING"));
    }

    @Test
    void shouldRejectDuplicatePhoneWithinSameTenant() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("OWNER"), List.of("STAFF_MANAGE"));
        String phone = nextPhone();

        CreateCustomerRequest req1 = CreateCustomerRequest.builder()
                .name("Anand R.")
                .phone(phone)
                .build();

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated());

        // Second customer with same phone in tenant A should return 409 Conflict
        CreateCustomerRequest req2 = CreateCustomerRequest.builder()
                .name("Anand Duplicate")
                .phone(phone)
                .build();

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldSearchCustomersWithFuzzyQuery() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("CASHIER"), List.of("CUSTOMER_VIEW"));

        // Pre-seeded customer Suresh Kumar (9876543210) exists in V3 migration
        mockMvc.perform(get("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .param("query", "Suresh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].name").value("Suresh Kumar"))
                .andExpect(jsonPath("$.data.items[0].phone").value("9876543210"));

        // Search by phone
        mockMvc.perform(get("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .param("query", "9876543210"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].customerCode").value("CUST-10001"));
    }

    @Test
    void shouldEncryptKycAndExposeOnlyMaskedValuesInResponse() throws Exception {
        String token = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("OWNER"), List.of("STAFF_MANAGE"));
        String phone = nextPhone();

        // Create new customer
        TenantContext.setTenantId(tenantA);
        CustomerResponse cust = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Karthik N.").phone(phone).build(),
                staffId, "STAFF");

        // Submit KYC with raw PAN and Aadhaar
        SubmitKycRequest kycReq = SubmitKycRequest.builder()
                .panNumber("ABCDE1234F")
                .aadhaarNumber("112233445566")
                .panDocumentUrl("minio://aurum/docs/pan.jpg")
                .photoUrl("minio://aurum/docs/photo.jpg")
                .build();

        mockMvc.perform(post("/api/v1/customers/" + cust.getId() + "/kyc")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(kycReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.panMasked").value("XXXXXX234F"))
                .andExpect(jsonPath("$.data.aadhaarMasked").value("XXXXXXXX5566"))
                .andExpect(jsonPath("$.data.kycStatus").value("PENDING"))
                // Raw numbers must NEVER be present in the response
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ABCDE1234F"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("112233445566"))));

        // Verify in database: stored strings must be encrypted
        CustomerKyc savedKyc = kycRepository.findByTenantIdAndCustomerId(tenantA, cust.getId()).orElseThrow();
        assertThat(savedKyc.getPanEncrypted()).isNotNull();
        assertThat(savedKyc.getPanEncrypted()).isNotEqualTo("ABCDE1234F");
        assertThat(savedKyc.getAadhaarEncrypted()).isNotNull();
        assertThat(savedKyc.getAadhaarEncrypted()).isNotEqualTo("112233445566");
    }

    @Test
    void shouldApproveKycAndRecordTimelineEvent() throws Exception {
        String managerToken = jwtService.generateAccessToken(tenantA, staffId, "STAFF", List.of("BRANCH_MANAGER"), List.of("STAFF_MANAGE"));
        String phone = nextPhone();

        TenantContext.setTenantId(tenantA);
        CustomerResponse cust = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Divya S.").phone(phone).build(),
                staffId, "STAFF");

        kycService.submitKyc(cust.getId(),
                SubmitKycRequest.builder().panNumber("ZYXWV9876A").build(),
                staffId, "STAFF");

        ReviewKycRequest reviewReq = ReviewKycRequest.builder()
                .status("VERIFIED")
                .build();

        mockMvc.perform(post("/api/v1/customers/" + cust.getId() + "/kyc/review")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kycStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.data.reviewedBy").value(staffId.toString()));

        // Check Customer 360 includes verified status and timeline events
        mockMvc.perform(get("/api/v1/customers/" + cust.getId() + "/360")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customer.kycStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.data.timeline").isNotEmpty());
    }

    @Test
    void shouldEnforceTenantIsolationForCustomers() throws Exception {
        String phone = nextPhone();

        // Create customer in Tenant A
        TenantContext.setTenantId(tenantA);
        CustomerResponse custA = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Tenant A Customer").phone(phone).build(),
                staffId, "STAFF");

        // Staff token in Tenant B
        String tokenB = jwtService.generateAccessToken(tenantB, UUID.randomUUID(), "STAFF", List.of("OWNER"), List.of("STAFF_MANAGE"));

        // Staff from Tenant B cannot view customer of Tenant A
        mockMvc.perform(get("/api/v1/customers/" + custA.getId())
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }
}

package com.aurum.customer.service;

import com.aurum.audit.service.AuditService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.api.CustomerDtos.*;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.domain.CustomerTimelineEvent;
import com.aurum.customer.repo.CustomerKycRepository;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.customer.repo.CustomerTimelineEventRepository;
import com.aurum.loyalty.service.ReferralService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerKycRepository kycRepository;
    private final CustomerTimelineEventRepository timelineRepository;
    private final KycService kycService;
    private final AuditService auditService;
    private final ReferralService referralService;
    private final com.aurum.loyalty.service.LoyaltyService loyaltyService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest req, UUID actorId, String actorType) {
        UUID tenantId = TenantContext.getTenantId();

        // 1. Duplicate Mobile Check per Tenant
        if (customerRepository.findByTenantIdAndPhone(tenantId, req.getPhone().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Customer with phone number " + req.getPhone() + " already exists in this store");
        }

        // 2. Generate Customer Code
        long count = customerRepository.countByTenantId(tenantId);
        String customerCode = String.format("CUST-%05d", count + 1);
        while (customerRepository.findByTenantIdAndCustomerCode(tenantId, customerCode).isPresent()) {
            count++;
            customerCode = String.format("CUST-%05d", count + 1);
        }

        // 3. Generate Referral Code
        String sanitizedName = req.getName().replaceAll("[^A-Za-z]", "").toUpperCase();
        if (sanitizedName.length() < 3) sanitizedName = "AURUM";
        String prefix = sanitizedName.substring(0, Math.min(sanitizedName.length(), 4));
        int randomSuffix = 1000 + secureRandom.nextInt(9000);
        String referralCode = prefix + "-" + randomSuffix;
        while (customerRepository.findByTenantIdAndReferralCode(tenantId, referralCode).isPresent()) {
            randomSuffix = 1000 + secureRandom.nextInt(9000);
            referralCode = prefix + "-" + randomSuffix;
        }

        Customer customer = Customer.builder()
                .tenantId(tenantId)
                .customerCode(customerCode)
                .name(req.getName().trim())
                .phone(req.getPhone().trim())
                .email(req.getEmail() != null ? req.getEmail().trim() : null)
                .dob(req.getDob())
                .anniversary(req.getAnniversary())
                .gender(req.getGender() != null ? req.getGender() : "PREFER_NOT_TO_SAY")
                .addressLine1(req.getAddressLine1())
                .addressLine2(req.getAddressLine2())
                .city(req.getCity())
                .state(req.getState())
                .pincode(req.getPincode())
                .nomineeName(req.getNomineeName())
                .nomineeRelationship(req.getNomineeRelationship())
                .nomineePhone(req.getNomineePhone())
                .preferredLanguage(req.getPreferredLanguage() != null ? req.getPreferredLanguage() : "en")
                .referralCode(referralCode)
                .referredByCode(req.getReferredByCode())
                .branchId(req.getBranchId())
                .status("ACTIVE")
                .createdBy(actorId)
                .build();

        Customer saved = customerRepository.save(customer);

        // 3.5 Register Referral if referred_by_code is supplied
        if (req.getReferredByCode() != null && !req.getReferredByCode().isBlank()) {
            try {
                referralService.registerReferral(tenantId, saved, req.getReferredByCode());
            } catch (Exception e) {
                log.warn("Failed to register referral for customer {}: {}", saved.getId(), e.getMessage());
            }
        }

        // 4. Record Timeline Event
        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(saved.getId())
                .eventType("REGISTERED")
                .title("Customer Profile Created")
                .description("Customer registered with code " + customerCode)
                .actorType(actorType != null ? actorType : "STAFF")
                .actorId(actorId)
                .build());

        // 5. Audit Log
        auditService.record(
                tenantId,
                actorId != null ? actorId : saved.getId(),
                actorType != null ? actorType : "STAFF",
                "CREATE_CUSTOMER",
                "Customer",
                saved.getId().toString(),
                null,
                "{\"customerCode\":\"" + customerCode + "\",\"phone\":\"" + saved.getPhone() + "\"}",
                null
        );

        return mapToResponse(saved, "PENDING");
    }

    @Transactional
    public CustomerResponse updateCustomer(UUID customerId, UpdateCustomerRequest req, UUID actorId, String actorType) {
        UUID tenantId = TenantContext.getTenantId();
        Customer customer = customerRepository.findById(customerId)
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));

        customer.setName(req.getName().trim());
        if (req.getEmail() != null) customer.setEmail(req.getEmail().trim());
        if (req.getDob() != null) customer.setDob(req.getDob());
        if (req.getAnniversary() != null) customer.setAnniversary(req.getAnniversary());
        if (req.getGender() != null) customer.setGender(req.getGender());
        if (req.getAddressLine1() != null) customer.setAddressLine1(req.getAddressLine1());
        if (req.getAddressLine2() != null) customer.setAddressLine2(req.getAddressLine2());
        if (req.getCity() != null) customer.setCity(req.getCity());
        if (req.getState() != null) customer.setState(req.getState());
        if (req.getPincode() != null) customer.setPincode(req.getPincode());
        if (req.getNomineeName() != null) customer.setNomineeName(req.getNomineeName());
        if (req.getNomineeRelationship() != null) customer.setNomineeRelationship(req.getNomineeRelationship());
        if (req.getNomineePhone() != null) customer.setNomineePhone(req.getNomineePhone());
        if (req.getPreferredLanguage() != null) customer.setPreferredLanguage(req.getPreferredLanguage());
        if (req.getBranchId() != null) customer.setBranchId(req.getBranchId());

        Customer saved = customerRepository.save(customer);

        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(saved.getId())
                .eventType("PROFILE_UPDATED")
                .title("Customer Profile Updated")
                .description("Profile details were modified.")
                .actorType(actorType != null ? actorType : "STAFF")
                .actorId(actorId)
                .build());

        String kycStatus = getKycStatus(tenantId, saved.getId());
        return mapToResponse(saved, kycStatus);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        Customer customer = customerRepository.findById(customerId)
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));

        return mapToResponse(customer, getKycStatus(tenantId, customer.getId()));
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerByPhone(String phone) {
        UUID tenantId = TenantContext.getTenantId();
        Customer customer = customerRepository.findByTenantIdAndPhone(tenantId, phone.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found with phone " + phone));

        return mapToResponse(customer, getKycStatus(tenantId, customer.getId()));
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> searchCustomers(String query, String status, UUID branchId, Pageable pageable) {
        UUID tenantId = TenantContext.getTenantId();
        return customerRepository.searchCustomers(tenantId, query, status, branchId, pageable)
                .map(c -> mapToResponse(c, getKycStatus(tenantId, c.getId())));
    }

    @Transactional
    public CustomerResponse mergeCustomers(MergeCustomerRequest req, UUID actorId) {
        UUID tenantId = TenantContext.getTenantId();

        Customer source = customerRepository.findById(req.getSourceCustomerId())
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Source customer not found"));

        Customer target = customerRepository.findById(req.getTargetCustomerId())
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Target customer not found"));

        if (source.getId().equals(target.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot merge customer into itself");
        }

        source.setStatus("MERGED");
        source.setMergedIntoCustomerId(target.getId());
        customerRepository.save(source);

        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(source.getId())
                .eventType("CUSTOMER_MERGED")
                .title("Customer Account Merged")
                .description("Merged into " + target.getCustomerCode() + " (" + target.getName() + "). Reason: " + req.getReason())
                .actorType("STAFF")
                .actorId(actorId)
                .build());

        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(target.getId())
                .eventType("CUSTOMER_MERGED")
                .title("Duplicate Account Absorbed")
                .description("Absorbed source customer " + source.getCustomerCode() + " (" + source.getName() + ")")
                .actorType("STAFF")
                .actorId(actorId)
                .build());

        auditService.record(
                tenantId,
                actorId,
                "STAFF",
                "MERGE_CUSTOMER",
                "Customer",
                source.getId().toString(),
                "{\"status\":\"ACTIVE\"}",
                "{\"status\":\"MERGED\",\"mergedInto\":\"" + target.getId() + "\"}",
                null
        );

        return mapToResponse(target, getKycStatus(tenantId, target.getId()));
    }

    @Transactional(readOnly = true)
    public Customer360Response getCustomer360(UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        Customer customer = customerRepository.findById(customerId)
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));

        CustomerKycResponse kycResponse = kycService.getKycByCustomerId(customerId).orElse(null);
        List<CustomerTimelineResponse> timelineEvents = timelineRepository
                .findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId)
                .stream()
                .map(this::mapTimelineToResponse)
                .toList();

        int loyaltyPts = 0;
        try {
            loyaltyPts = (int) loyaltyService.getAccountSummary(tenantId, customerId).getTotalPointsBalance().longValue();
        } catch (Exception ignored) {}

        return Customer360Response.builder()
                .customer(mapToResponse(customer, kycResponse != null ? kycResponse.getKycStatus() : "NOT_SUBMITTED"))
                .kyc(kycResponse)
                .timeline(timelineEvents)
                .activeSchemesCount(0) // Aggregated in Phase 3
                .totalInvestedPaise(0L) // Aggregated in Phase 3 & 4
                .goldWeightAccumulatedGrams(BigDecimal.ZERO)
                .digiGoldBalanceGrams(BigDecimal.ZERO) // Aggregated in Phase 5
                .loyaltyPoints(loyaltyPts)
                .build();
    }

    @Transactional(readOnly = true)
    public List<CustomerTimelineResponse> getCustomerTimeline(UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return timelineRepository
                .findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId)
                .stream()
                .map(this::mapTimelineToResponse)
                .toList();
    }

    private String getKycStatus(UUID tenantId, UUID customerId) {
        return kycRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .map(k -> k.getKycStatus())
                .orElse("NOT_SUBMITTED");
    }

    private CustomerResponse mapToResponse(Customer c, String kycStatus) {
        return CustomerResponse.builder()
                .id(c.getId())
                .tenantId(c.getTenantId())
                .customerCode(c.getCustomerCode())
                .name(c.getName())
                .phone(c.getPhone())
                .email(c.getEmail())
                .dob(c.getDob())
                .anniversary(c.getAnniversary())
                .gender(c.getGender())
                .addressLine1(c.getAddressLine1())
                .addressLine2(c.getAddressLine2())
                .city(c.getCity())
                .state(c.getState())
                .pincode(c.getPincode())
                .nomineeName(c.getNomineeName())
                .nomineeRelationship(c.getNomineeRelationship())
                .nomineePhone(c.getNomineePhone())
                .preferredLanguage(c.getPreferredLanguage())
                .referralCode(c.getReferralCode())
                .referredByCode(c.getReferredByCode())
                .branchId(c.getBranchId())
                .status(c.getStatus())
                .kycStatus(kycStatus)
                .createdAt(c.getCreatedAt())
                .build();
    }

    private CustomerTimelineResponse mapTimelineToResponse(CustomerTimelineEvent e) {
        return CustomerTimelineResponse.builder()
                .id(e.getId())
                .customerId(e.getCustomerId())
                .eventType(e.getEventType())
                .title(e.getTitle())
                .description(e.getDescription())
                .metadataJson(e.getMetadataJson())
                .actorType(e.getActorType())
                .actorId(e.getActorId())
                .createdAt(e.getCreatedAt())
                .build();
    }
}

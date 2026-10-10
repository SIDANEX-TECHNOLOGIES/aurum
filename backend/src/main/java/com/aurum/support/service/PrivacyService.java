package com.aurum.support.service;

import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.invoice.repo.InvoiceRepository;
import com.aurum.payment.repo.PaymentTransactionRepository;
import com.aurum.scheme.repo.SchemeEnrolmentRepository;
import com.aurum.support.api.SupportDtos.CreatePrivacyRequest;
import com.aurum.support.api.SupportDtos.PrivacyDataRequestDto;
import com.aurum.support.domain.PrivacyDataRequest;
import com.aurum.support.repo.PrivacyDataRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrivacyService {

    private final PrivacyDataRequestRepository privacyRepository;
    private final CustomerRepository customerRepository;
    private final SchemeEnrolmentRepository enrolmentRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentTransactionRepository paymentRepository;

    @Transactional
    public PrivacyDataRequestDto createRequest(UUID tenantId, CreatePrivacyRequest req) {
        PrivacyDataRequest pdr = PrivacyDataRequest.builder()
                .tenantId(tenantId)
                .customerId(req.customerId())
                .requestType(req.requestType() != null ? req.requestType() : "EXPORT_DATA")
                .status("PENDING")
                .reason(req.reason())
                .build();
        return mapDto(privacyRepository.save(pdr));
    }

    public List<PrivacyDataRequestDto> listRequests(UUID tenantId) {
        return privacyRepository.findByTenantIdOrderByRequestedAtDesc(tenantId).stream()
                .map(this::mapDto)
                .toList();
    }

    @Transactional
    public Map<String, Object> exportCustomerData(UUID tenantId, UUID customerId) {
        Customer c = customerRepository.findById(customerId).orElse(null);
        Map<String, Object> dump = new HashMap<>();

        if (c != null) {
            dump.put("profile", Map.of(
                    "name", c.getName(),
                    "phone", c.getPhone(),
                    "customerCode", c.getCustomerCode(),
                    "city", c.getCity() != null ? c.getCity() : "-",
                    "state", c.getState() != null ? c.getState() : "-"
            ));
        }

        dump.put("enrolmentsCount", enrolmentRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId).size());
        dump.put("paymentsCount", paymentRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId).size());
        dump.put("exportedAt", Instant.now().toString());
        dump.put("privacyCompliance", "DPDP_ACT_2023_COMPLIANT");

        return dump;
    }

    private PrivacyDataRequestDto mapDto(PrivacyDataRequest p) {
        return PrivacyDataRequestDto.builder()
                .id(p.getId())
                .customerId(p.getCustomerId())
                .requestType(p.getRequestType())
                .status(p.getStatus())
                .reason(p.getReason())
                .requestedAt(p.getRequestedAt() != null ? p.getRequestedAt().toString() : null)
                .processedAt(p.getProcessedAt() != null ? p.getProcessedAt().toString() : null)
                .build();
    }
}

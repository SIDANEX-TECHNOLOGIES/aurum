package com.aurum.customer.service;

import com.aurum.audit.service.AuditService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.api.CustomerDtos.*;
import com.aurum.customer.domain.CustomerKyc;
import com.aurum.customer.domain.CustomerTimelineEvent;
import com.aurum.customer.repo.CustomerKycRepository;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.customer.repo.CustomerTimelineEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class KycService {

    private final CustomerKycRepository kycRepository;
    private final CustomerRepository customerRepository;
    private final CustomerTimelineEventRepository timelineRepository;
    private final KycEncryptionService encryptionService;
    private final AuditService auditService;

    @Transactional
    public CustomerKycResponse submitKyc(UUID customerId, SubmitKycRequest req, UUID actorId, String actorType) {
        UUID tenantId = TenantContext.getTenantId();
        var customer = customerRepository.findById(customerId)
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));

        CustomerKyc kyc = kycRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .orElseGet(() -> CustomerKyc.builder()
                        .tenantId(tenantId)
                        .customerId(customerId)
                        .build());

        if (req.getPanNumber() != null && !req.getPanNumber().isBlank()) {
            kyc.setPanEncrypted(encryptionService.encrypt(req.getPanNumber().trim().toUpperCase()));
            kyc.setPanMasked(encryptionService.maskPan(req.getPanNumber()));
        }

        if (req.getAadhaarNumber() != null && !req.getAadhaarNumber().isBlank()) {
            kyc.setAadhaarEncrypted(encryptionService.encrypt(req.getAadhaarNumber().trim()));
            kyc.setAadhaarMasked(encryptionService.maskAadhaar(req.getAadhaarNumber()));
        }

        if (req.getPanDocumentUrl() != null) kyc.setPanDocumentUrl(req.getPanDocumentUrl());
        if (req.getAadhaarFrontUrl() != null) kyc.setAadhaarFrontUrl(req.getAadhaarFrontUrl());
        if (req.getAadhaarBackUrl() != null) kyc.setAadhaarBackUrl(req.getAadhaarBackUrl());
        if (req.getPhotoUrl() != null) kyc.setPhotoUrl(req.getPhotoUrl());
        if (req.getAddressProofUrl() != null) kyc.setAddressProofUrl(req.getAddressProofUrl());

        kyc.setKycStatus("PENDING");
        kyc.setRejectionReason(null);
        kyc.setReviewedBy(null);
        kyc.setReviewedAt(null);

        CustomerKyc saved = kycRepository.save(kyc);

        // Append to Timeline
        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .eventType("KYC_SUBMITTED")
                .title("KYC Documents Submitted")
                .description("Customer submitted PAN / Aadhaar for verification.")
                .actorType(actorType != null ? actorType : "CUSTOMER")
                .actorId(actorId)
                .build());

        // Audit Log
        auditService.record(
                tenantId,
                actorId != null ? actorId : customerId,
                actorType != null ? actorType : "CUSTOMER",
                "SUBMIT_KYC",
                "CustomerKyc",
                saved.getId().toString(),
                null,
                "{\"status\":\"PENDING\",\"panMasked\":\"" + saved.getPanMasked() + "\"}",
                null
        );

        return mapToResponse(saved);
    }

    @Transactional
    public CustomerKycResponse reviewKyc(UUID customerId, ReviewKycRequest req, UUID reviewerStaffId) {
        UUID tenantId = TenantContext.getTenantId();
        CustomerKyc kyc = kycRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "KYC record not found"));

        String status = req.getStatus().trim().toUpperCase();
        if (!status.equals("VERIFIED") && !status.equals("REJECTED")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be VERIFIED or REJECTED");
        }

        kyc.setKycStatus(status);
        kyc.setReviewedBy(reviewerStaffId);
        kyc.setReviewedAt(OffsetDateTime.now());
        if (status.equals("REJECTED")) {
            kyc.setRejectionReason(req.getRejectionReason());
        } else {
            kyc.setRejectionReason(null);
        }

        CustomerKyc saved = kycRepository.save(kyc);

        // Append to Timeline
        timelineRepository.save(CustomerTimelineEvent.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .eventType(status.equals("VERIFIED") ? "KYC_VERIFIED" : "KYC_REJECTED")
                .title(status.equals("VERIFIED") ? "KYC Approved" : "KYC Rejected")
                .description(status.equals("VERIFIED")
                        ? "KYC documents verified and approved."
                        : "KYC rejected. Reason: " + req.getRejectionReason())
                .actorType("STAFF")
                .actorId(reviewerStaffId)
                .build());

        // Audit Log
        auditService.record(
                tenantId,
                reviewerStaffId,
                "STAFF",
                status.equals("VERIFIED") ? "APPROVE_KYC" : "REJECT_KYC",
                "CustomerKyc",
                saved.getId().toString(),
                "{\"status\":\"PENDING\"}",
                "{\"status\":\"" + status + "\",\"reviewer\":\"" + reviewerStaffId + "\"}",
                null
        );

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public Optional<CustomerKycResponse> getKycByCustomerId(UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return kycRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Page<CustomerKycResponse> getPendingKycReviews(Pageable pageable) {
        UUID tenantId = TenantContext.getTenantId();
        return kycRepository.findByTenantIdAndKycStatus(tenantId, "PENDING", pageable)
                .map(this::mapToResponse);
    }

    public CustomerKycResponse mapToResponse(CustomerKyc k) {
        return CustomerKycResponse.builder()
                .id(k.getId())
                .customerId(k.getCustomerId())
                .panMasked(k.getPanMasked())
                .aadhaarMasked(k.getAadhaarMasked())
                .panDocumentUrl(k.getPanDocumentUrl())
                .aadhaarFrontUrl(k.getAadhaarFrontUrl())
                .aadhaarBackUrl(k.getAadhaarBackUrl())
                .photoUrl(k.getPhotoUrl())
                .addressProofUrl(k.getAddressProofUrl())
                .kycStatus(k.getKycStatus())
                .rejectionReason(k.getRejectionReason())
                .reviewedBy(k.getReviewedBy())
                .reviewedAt(k.getReviewedAt())
                .createdAt(k.getCreatedAt())
                .build();
    }
}

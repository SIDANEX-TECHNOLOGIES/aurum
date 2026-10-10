package com.aurum.customer.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.api.PageResponse;
import com.aurum.customer.api.CustomerDtos.*;
import com.aurum.customer.service.KycService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customer KYC", description = "Customer KYC Verification & Approval")
public class CustomerKycController {

    private final KycService kycService;

    @PostMapping("/{customerId}/kyc")
    @Operation(summary = "Submit KYC documents for a customer")
    public ResponseEntity<ApiResponse<CustomerKycResponse>> submitKyc(
            @PathVariable UUID customerId,
            @Valid @RequestBody SubmitKycRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        return ResponseEntity.ok(ApiResponse.ok(kycService.submitKyc(customerId, req, actorId, "STAFF")));
    }

    @GetMapping("/{customerId}/kyc")
    @Operation(summary = "Get KYC details for a customer (masked)")
    public ResponseEntity<ApiResponse<CustomerKycResponse>> getKyc(@PathVariable UUID customerId) {
        return kycService.getKycByCustomerId(customerId)
                .map(k -> ResponseEntity.ok(ApiResponse.ok(k)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "KYC not found for customer"));
    }

    @PostMapping("/me/kyc")
    @Operation(summary = "Self-service KYC submission from mobile app")
    public ResponseEntity<ApiResponse<CustomerKycResponse>> submitMyKyc(
            @Valid @RequestBody SubmitKycRequest req,
            Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(ApiResponse.ok(kycService.submitKyc(customerId, req, customerId, "CUSTOMER")));
    }

    @GetMapping("/me/kyc")
    @Operation(summary = "Get current customer KYC status")
    public ResponseEntity<ApiResponse<CustomerKycResponse>> getMyKyc(Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        return kycService.getKycByCustomerId(customerId)
                .map(k -> ResponseEntity.ok(ApiResponse.ok(k)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "KYC not found"));
    }

    @PostMapping("/{customerId}/kyc/review")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    @Operation(summary = "Approve or reject customer KYC submission")
    public ResponseEntity<ApiResponse<CustomerKycResponse>> reviewKyc(
            @PathVariable UUID customerId,
            @Valid @RequestBody ReviewKycRequest req,
            Authentication auth) {
        UUID reviewerStaffId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(ApiResponse.ok(kycService.reviewKyc(customerId, req, reviewerStaffId)));
    }

    @GetMapping("/kyc/pending")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    @Operation(summary = "List pending KYC reviews for staff back-office")
    public ResponseEntity<ApiResponse<PageResponse<CustomerKycResponse>>> getPendingReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<CustomerKycResponse> result = kycService.getPendingKycReviews(
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }
}

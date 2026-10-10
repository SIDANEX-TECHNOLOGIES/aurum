package com.aurum.customer.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class CustomerDtos {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateCustomerRequest {
        @NotBlank(message = "Customer name is required")
        private String name;

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^[0-9]{10}$", message = "Phone must be a valid 10-digit number")
        private String phone;

        private String email;
        private LocalDate dob;
        private LocalDate anniversary;
        private String gender;
        private String addressLine1;
        private String addressLine2;
        private String city;
        private String state;
        private String pincode;
        private String nomineeName;
        private String nomineeRelationship;
        private String nomineePhone;
        private String preferredLanguage;
        private String referredByCode;
        private UUID branchId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateCustomerRequest {
        @NotBlank(message = "Customer name is required")
        private String name;

        private String email;
        private LocalDate dob;
        private LocalDate anniversary;
        private String gender;
        private String addressLine1;
        private String addressLine2;
        private String city;
        private String state;
        private String pincode;
        private String nomineeName;
        private String nomineeRelationship;
        private String nomineePhone;
        private String preferredLanguage;
        private UUID branchId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerResponse {
        private UUID id;
        private UUID tenantId;
        private String customerCode;
        private String name;
        private String phone;
        private String email;
        private LocalDate dob;
        private LocalDate anniversary;
        private String gender;
        private String addressLine1;
        private String addressLine2;
        private String city;
        private String state;
        private String pincode;
        private String nomineeName;
        private String nomineeRelationship;
        private String nomineePhone;
        private String preferredLanguage;
        private String referralCode;
        private String referredByCode;
        private UUID branchId;
        private String status;
        private String kycStatus;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubmitKycRequest {
        private String panNumber;
        private String aadhaarNumber;
        private String panDocumentUrl;
        private String aadhaarFrontUrl;
        private String aadhaarBackUrl;
        private String photoUrl;
        private String addressProofUrl;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewKycRequest {
        @NotBlank(message = "Status is required (VERIFIED or REJECTED)")
        private String status;
        private String rejectionReason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerKycResponse {
        private UUID id;
        private UUID customerId;
        private String panMasked;
        private String aadhaarMasked;
        private String panDocumentUrl;
        private String aadhaarFrontUrl;
        private String aadhaarBackUrl;
        private String photoUrl;
        private String addressProofUrl;
        private String kycStatus;
        private String rejectionReason;
        private UUID reviewedBy;
        private OffsetDateTime reviewedAt;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerTimelineResponse {
        private UUID id;
        private UUID customerId;
        private String eventType;
        private String title;
        private String description;
        private String metadataJson;
        private String actorType;
        private UUID actorId;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Customer360Response {
        private CustomerResponse customer;
        private CustomerKycResponse kyc;
        private List<CustomerTimelineResponse> timeline;
        private int activeSchemesCount;
        private Long totalInvestedPaise;
        private BigDecimal goldWeightAccumulatedGrams;
        private BigDecimal digiGoldBalanceGrams;
        private int loyaltyPoints;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MergeCustomerRequest {
        private UUID sourceCustomerId;
        private UUID targetCustomerId;
        private String reason;
    }
}

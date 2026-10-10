package com.aurum.auth.api;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StaffLoginRequest {
        @NotBlank(message = "Username or phone is required")
        private String usernameOrPhone;

        @NotBlank(message = "Password is required")
        private String password;

        private String tenantCode;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StaffLoginResponse {
        private String accessToken;
        private String refreshToken;
        private long expiresIn;
        private StaffSummary staff;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StaffSummary {
        private UUID id;
        private UUID tenantId;
        private String code;
        private String name;
        private String phone;
        private String email;
        private String designation;
        private UUID branchId;
        private List<String> roles;
        private List<String> permissions;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerOtpSendRequest {
        @NotBlank(message = "Mobile number is required")
        private String mobileNumber;

        private String tenantCode;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerOtpVerifyRequest {
        @NotBlank(message = "Mobile number is required")
        private String mobileNumber;

        @NotBlank(message = "OTP is required")
        private String otp;

        private String tenantCode;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerAuthResponse {
        private String accessToken;
        private String refreshToken;
        private long expiresIn;
        private UUID customerId;
        private String mobileNumber;
        private boolean isNewCustomer;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RefreshTokenRequest {
        @NotBlank(message = "Refresh token is required")
        private String refreshToken;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TokenResponse {
        private String accessToken;
        private String refreshToken;
        private long expiresIn;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeviceRegistrationRequest {
        @NotBlank(message = "Device ID is required")
        private String deviceId;

        private String fcmToken;
        private String platform;
    }
}

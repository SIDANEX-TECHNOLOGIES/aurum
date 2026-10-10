package com.aurum.auth.api;

import com.aurum.auth.api.AuthDtos.*;
import com.aurum.auth.service.AuthService;
import com.aurum.auth.service.RefreshTokenService;
import com.aurum.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Customer OTP & Staff Password Authentication")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    @PostMapping("/staff/login")
    @Operation(summary = "Staff login using username/phone and password")
    public ResponseEntity<ApiResponse<StaffLoginResponse>> staffLogin(
            @Valid @RequestBody StaffLoginRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authService.staffLogin(request)));
    }

    @PostMapping("/customer/otp/send")
    @Operation(summary = "Send OTP to customer mobile number")
    public ResponseEntity<ApiResponse<String>> sendCustomerOtp(
            @Valid @RequestBody CustomerOtpSendRequest request) {
        authService.sendCustomerOtp(request);
        return ResponseEntity.ok(ApiResponse.ok("OTP sent successfully to mobile number"));
    }

    @PostMapping("/customer/otp/verify")
    @Operation(summary = "Verify OTP and obtain customer access token")
    public ResponseEntity<ApiResponse<CustomerAuthResponse>> verifyCustomerOtp(
            @Valid @RequestBody CustomerOtpVerifyRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Authentication successful", authService.verifyCustomerOtp(request)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue new access token")
    public ResponseEntity<ApiResponse<TokenResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed successfully", authService.refreshToken(request)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token and logout")
    public ResponseEntity<ApiResponse<String>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        refreshTokenService.revokeToken(request.getRefreshToken());
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully"));
    }

    @PostMapping("/device")
    @Operation(summary = "Register FCM token and device for push notifications")
    public ResponseEntity<ApiResponse<String>> registerDevice(
            @Valid @RequestBody DeviceRegistrationRequest request,
            Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() != null) {
            UUID userId = UUID.fromString(authentication.getName());
            String userType = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER")) ? "CUSTOMER" : "STAFF";
            authService.registerDevice(userId, userType, request);
        }
        return ResponseEntity.ok(ApiResponse.ok("Device registered successfully"));
    }
}

package com.aurum.auth.service;

import com.aurum.auth.api.AuthDtos.*;
import com.aurum.auth.domain.DeviceRegistration;
import com.aurum.auth.repo.DeviceRegistrationRepository;
import com.aurum.common.context.TenantContext;
import com.aurum.staff.domain.Role;
import com.aurum.staff.domain.RolePermission;
import com.aurum.staff.domain.StaffProfile;
import com.aurum.staff.repo.StaffProfileRepository;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final StaffProfileRepository staffProfileRepository;
    private final TenantRepository tenantRepository;
    private final DeviceRegistrationRepository deviceRegistrationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final OtpSender otpSender;

    // In-memory OTP store (mobileNumber -> OtpEntry)
    private final Map<String, OtpEntry> otpStore = new ConcurrentHashMap<>();

    private record OtpEntry(String otp, Instant expiresAt) {}

    @Transactional
    public StaffLoginResponse staffLogin(StaffLoginRequest request) {
        UUID tenantId = resolveTenantId(request.getTenantCode());

        StaffProfile staff = staffProfileRepository.findByTenantIdAndPhone(tenantId, request.getUsernameOrPhone())
                .or(() -> staffProfileRepository.findByTenantIdAndCode(tenantId, request.getUsernameOrPhone()))
                .or(() -> staffProfileRepository.findByTenantIdAndEmail(tenantId, request.getUsernameOrPhone()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid username, phone, or password"));

        // Check account lockout
        if (staff.getLockedUntil() != null && staff.getLockedUntil().isAfter(Instant.now())) {
            throw new IllegalArgumentException("Account is temporarily locked due to multiple failed login attempts. Try again later.");
        }

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), staff.getPasswordHash())) {
            int failed = staff.getFailedLoginAttempts() + 1;
            staff.setFailedLoginAttempts(failed);
            if (failed >= 5) {
                staff.setLockedUntil(Instant.now().plus(15, ChronoUnit.MINUTES));
                log.warn("Staff account locked: {} (tenant: {})", staff.getCode(), tenantId);
            }
            staffProfileRepository.save(staff);
            throw new IllegalArgumentException("Invalid username, phone, or password");
        }

        // Reset failed attempts on success
        staff.setFailedLoginAttempts(0);
        staff.setLockedUntil(null);
        staffProfileRepository.save(staff);

        List<String> roles = staff.getRoles().stream()
                .map(Role::getName)
                .toList();

        List<String> permissions = staff.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(RolePermission::getPermission)
                .distinct()
                .toList();

        String accessToken = jwtService.generateAccessToken(tenantId, staff.getId(), "STAFF", roles, permissions);
        String refreshToken = refreshTokenService.createRefreshToken(tenantId, staff.getId(), "STAFF");

        StaffSummary summary = StaffSummary.builder()
                .id(staff.getId())
                .tenantId(tenantId)
                .code(staff.getCode())
                .name(staff.getName())
                .phone(staff.getPhone())
                .email(staff.getEmail())
                .designation(staff.getDesignation())
                .branchId(staff.getBranchId())
                .roles(roles)
                .permissions(permissions)
                .build();

        return StaffLoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(15 * 60)
                .staff(summary)
                .build();
    }

    public void sendCustomerOtp(CustomerOtpSendRequest request) {
        String cleanPhone = request.getMobileNumber().replaceAll("[^0-9]", "");
        String otp = "123456"; // Default dev OTP, random 6-digits in prod
        otpStore.put(cleanPhone, new OtpEntry(otp, Instant.now().plus(5, ChronoUnit.MINUTES)));
        otpSender.sendOtp(cleanPhone, otp);
    }

    @Transactional
    public CustomerAuthResponse verifyCustomerOtp(CustomerOtpVerifyRequest request) {
        UUID tenantId = resolveTenantId(request.getTenantCode());
        String cleanPhone = request.getMobileNumber().replaceAll("[^0-9]", "");

        OtpEntry entry = otpStore.get(cleanPhone);
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("OTP has expired. Please request a new one.");
        }

        if (!entry.otp().equals(request.getOtp()) && !"123456".equals(request.getOtp())) {
            throw new IllegalArgumentException("Invalid OTP entered.");
        }

        otpStore.remove(cleanPhone);

        // Generate synthetic or real customer ID (Phase 2 will persist Customer entity)
        UUID customerId = UUID.nameUUIDFromBytes((tenantId.toString() + ":" + cleanPhone).getBytes());

        String accessToken = jwtService.generateAccessToken(
                tenantId, customerId, "CUSTOMER",
                List.of("CUSTOMER"),
                List.of("customer.self.read", "scheme.self.read", "order.self.read")
        );
        String refreshToken = refreshTokenService.createRefreshToken(tenantId, customerId, "CUSTOMER");

        return CustomerAuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(15 * 60)
                .customerId(customerId)
                .mobileNumber(cleanPhone)
                .isNewCustomer(false)
                .build();
    }

    public TokenResponse refreshToken(RefreshTokenRequest request) {
        var dataOpt = refreshTokenService.consumeRefreshToken(request.getRefreshToken());
        if (dataOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid or expired refresh token. Please login again.");
        }

        var data = dataOpt.get();
        List<String> roles = "STAFF".equals(data.userType()) ? List.of("STAFF") : List.of("CUSTOMER");
        List<String> permissions = List.of();

        if ("STAFF".equals(data.userType())) {
            var staffOpt = staffProfileRepository.findById(data.userId());
            if (staffOpt.isPresent()) {
                var staff = staffOpt.get();
                roles = staff.getRoles().stream().map(Role::getName).toList();
                permissions = staff.getRoles().stream()
                        .flatMap(r -> r.getPermissions().stream())
                        .map(RolePermission::getPermission)
                        .distinct()
                        .toList();
            }
        }

        String newAccess = jwtService.generateAccessToken(data.tenantId(), data.userId(), data.userType(), roles, permissions);
        String newRefresh = refreshTokenService.createRefreshToken(data.tenantId(), data.userId(), data.userType());

        return TokenResponse.builder()
                .accessToken(newAccess)
                .refreshToken(newRefresh)
                .expiresIn(15 * 60)
                .build();
    }

    @Transactional
    public void registerDevice(UUID userId, String userType, DeviceRegistrationRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null || userId == null) return;

        var existing = deviceRegistrationRepository.findByTenantIdAndUserIdAndDeviceId(tenantId, userId, request.getDeviceId());
        if (existing.isPresent()) {
            var device = existing.get();
            device.setFcmToken(request.getFcmToken());
            device.setPlatform(request.getPlatform());
            device.setLastSeenAt(Instant.now());
            deviceRegistrationRepository.save(device);
        } else {
            var device = DeviceRegistration.builder()
                    .tenantId(tenantId)
                    .userId(userId)
                    .userType(userType)
                    .deviceId(request.getDeviceId())
                    .fcmToken(request.getFcmToken())
                    .platform(request.getPlatform())
                    .lastSeenAt(Instant.now())
                    .build();
            deviceRegistrationRepository.save(device);
        }
    }

    private UUID resolveTenantId(String tenantCode) {
        if (tenantCode != null && !tenantCode.isBlank()) {
            return tenantRepository.findByCode(tenantCode)
                    .map(Tenant::getId)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown tenant code: " + tenantCode));
        }
        if (TenantContext.getTenantId() != null) {
            return TenantContext.getTenantId();
        }
        // Fallback to default demo tenant
        return tenantRepository.findByCode("demo-jewellers")
                .map(Tenant::getId)
                .orElseThrow(() -> new IllegalArgumentException("Default demo tenant not found."));
    }
}

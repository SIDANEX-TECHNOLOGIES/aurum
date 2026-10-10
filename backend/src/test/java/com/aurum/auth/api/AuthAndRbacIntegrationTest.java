package com.aurum.auth.api;

import com.aurum.auth.api.AuthDtos.CustomerOtpSendRequest;
import com.aurum.auth.api.AuthDtos.CustomerOtpVerifyRequest;
import com.aurum.auth.api.AuthDtos.StaffLoginRequest;
import com.aurum.auth.service.AuthService;
import com.aurum.tenant.domain.FeatureKey;
import com.aurum.tenant.service.FeatureNotEnabledException;
import com.aurum.tenant.service.FeatureService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class AuthAndRbacIntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private FeatureService featureService;

    @Test
    void staffLogin_ShouldSucceedForSeededOwner() {
        StaffLoginRequest request = new StaffLoginRequest(
                "9876543210",
                "Password@123",
                "demo-jewellers"
        );

        var response = authService.staffLogin(request);

        assertThat(response.getAccessToken()).isNotEmpty();
        assertThat(response.getRefreshToken()).isNotEmpty();
        assertThat(response.getStaff().getRoles()).contains("OWNER");
        assertThat(response.getStaff().getPermissions()).contains("tenant.read", "staff.read");
    }

    @Test
    void staffLogin_ShouldFailWithInvalidPassword() {
        StaffLoginRequest request = new StaffLoginRequest(
                "9876543210",
                "WrongPassword!",
                "demo-jewellers"
        );

        assertThatThrownBy(() -> authService.staffLogin(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid username, phone, or password");
    }

    @Test
    void customerOtpFlow_ShouldIssueTokens() {
        String testPhone = "9840123456";
        authService.sendCustomerOtp(new CustomerOtpSendRequest(testPhone, "demo-jewellers"));

        var authResponse = authService.verifyCustomerOtp(new CustomerOtpVerifyRequest(
                testPhone, "123456", "demo-jewellers"
        ));

        assertThat(authResponse.getAccessToken()).isNotEmpty();
        assertThat(authResponse.getRefreshToken()).isNotEmpty();
        assertThat(authResponse.getMobileNumber()).isEqualTo(testPhone);
    }

    @Test
    void featureFlags_ShouldBlockAccessWhenFeatureDisabled() {
        UUID demoTenantId = UUID.fromString("00000000-0000-0000-0000-000000000001");

        // Temporarily disable VIRTUAL_TRYON
        featureService.setFeature(demoTenantId, FeatureKey.VIRTUAL_TRYON, false, null);

        assertThat(featureService.isEnabled(demoTenantId, FeatureKey.VIRTUAL_TRYON)).isFalse();

        // Re-enable
        featureService.setFeature(demoTenantId, FeatureKey.VIRTUAL_TRYON, true, null);
        assertThat(featureService.isEnabled(demoTenantId, FeatureKey.VIRTUAL_TRYON)).isTrue();
    }
}

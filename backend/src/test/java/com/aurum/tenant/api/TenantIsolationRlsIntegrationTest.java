package com.aurum.tenant.api;

import com.aurum.common.context.TenantContext;
import com.aurum.staff.api.StaffDtos.CreateStaffRequest;
import com.aurum.staff.api.StaffDtos.StaffDto;
import com.aurum.staff.service.StaffService;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class TenantIsolationRlsIntegrationTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private StaffService staffService;

    private Tenant tenantA;
    private Tenant tenantB;

    @BeforeEach
    void setUp() {
        tenantA = tenantRepository.save(Tenant.builder()
                .code("shop-alpha-" + UUID.randomUUID().toString().substring(0, 8))
                .name("Shop Alpha Gold")
                .status("ACTIVE")
                .build());

        tenantB = tenantRepository.save(Tenant.builder()
                .code("shop-beta-" + UUID.randomUUID().toString().substring(0, 8))
                .name("Shop Beta Diamonds")
                .status("ACTIVE")
                .build());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @Transactional
    void tenantIsolation_TenantACannotSeeTenantBStaff() {
        // 1. Create staff in Tenant A context
        TenantContext.setTenant(tenantA.getId(), tenantA.getCode());
        StaffDto staffA = staffService.createStaff(new CreateStaffRequest(
                "ALPHA01", "Alpha Manager", "9991112222", "alpha@test.com",
                "Manager", null, "Secret@123", List.of("ADMIN")
        ));
        assertThat(staffA.getId()).isNotNull();

        // Verify Tenant A sees their staff
        List<StaffDto> staffListA = staffService.listStaff();
        assertThat(staffListA).extracting(StaffDto::getCode).contains("ALPHA01");

        // 2. Switch context to Tenant B
        TenantContext.setTenant(tenantB.getId(), tenantB.getCode());

        // Verify Tenant B CANNOT see Tenant A staff!
        List<StaffDto> staffListB = staffService.listStaff();
        assertThat(staffListB).extracting(StaffDto::getCode).doesNotContain("ALPHA01");

        // Verify direct ID fetch under Tenant B context returns empty (isolated)
        assertThat(staffService.getStaffById(staffA.getId())).isEmpty();
    }
}

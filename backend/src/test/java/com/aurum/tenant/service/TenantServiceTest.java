package com.aurum.tenant.service;

import com.aurum.tenant.api.TenantDto;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private com.aurum.tenant.repo.TenantBrandingRepository brandingRepository;

    @Mock
    private com.aurum.tenant.repo.TenantFeatureRepository featureRepository;

    @Mock
    private com.aurum.tenant.repo.TenantDomainRepository domainRepository;

    @InjectMocks
    private TenantService tenantService;

    private Tenant testTenant;

    @BeforeEach
    void setUp() {
        testTenant = Tenant.builder()
                .id(UUID.randomUUID())
                .code("demo-jewellers")
                .name("Demo Jewellers & Co")
                .status("ACTIVE")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Test
    void findAllTenants_ShouldReturnMappedDtos() {
        when(tenantRepository.findAll()).thenReturn(List.of(testTenant));

        List<TenantDto> dtos = tenantService.findAllTenants();

        assertThat(dtos).hasSize(1);
        assertThat(dtos.get(0).getCode()).isEqualTo("demo-jewellers");
        assertThat(dtos.get(0).getName()).isEqualTo("Demo Jewellers & Co");
    }

    @Test
    void findByCode_ShouldReturnMappedDtoWhenExists() {
        when(tenantRepository.findByCode("demo-jewellers")).thenReturn(Optional.of(testTenant));

        Optional<TenantDto> dto = tenantService.findByCode("demo-jewellers");

        assertThat(dto).isPresent();
        assertThat(dto.get().getCode()).isEqualTo("demo-jewellers");
    }

    @Test
    void findByCode_ShouldReturnEmptyWhenNotFound() {
        when(tenantRepository.findByCode("unknown")).thenReturn(Optional.empty());

        Optional<TenantDto> dto = tenantService.findByCode("unknown");

        assertThat(dto).isEmpty();
    }
}

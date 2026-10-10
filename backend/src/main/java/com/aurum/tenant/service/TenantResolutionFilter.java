package com.aurum.tenant.service;

import com.aurum.common.context.TenantContext;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantDomainRepository;
import com.aurum.tenant.repo.TenantRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class TenantResolutionFilter extends OncePerRequestFilter {

    private final TenantRepository tenantRepository;
    private final TenantDomainRepository tenantDomainRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            // 1. Check X-Tenant-Code header (used for public endpoints)
            String tenantCodeHeader = request.getHeader("X-Tenant-Code");
            if (tenantCodeHeader != null && !tenantCodeHeader.isBlank()) {
                Optional<Tenant> tenantOpt = tenantRepository.findByCode(tenantCodeHeader.trim());
                tenantOpt.ifPresent(tenant -> TenantContext.setTenant(tenant.getId(), tenant.getCode()));
            }

            // 2. Check Host header if tenant context not set
            if (TenantContext.getTenantId() == null) {
                String host = request.getHeader("Host");
                if (host != null && !host.isBlank()) {
                    String domain = host.split(":")[0];
                    tenantDomainRepository.findByDomain(domain)
                            .flatMap(d -> tenantRepository.findById(d.getTenantId()))
                            .ifPresent(tenant -> TenantContext.setTenant(tenant.getId(), tenant.getCode()));
                }
            }

            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}

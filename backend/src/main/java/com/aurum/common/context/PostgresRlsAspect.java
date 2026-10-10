package com.aurum.common.context;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PostgresRlsAspect {

    private final JdbcTemplate jdbcTemplate;

    @Before("@within(org.springframework.transaction.annotation.Transactional) || @annotation(org.springframework.transaction.annotation.Transactional)")
    public void setPostgresTenantSession() {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId != null) {
            try {
                jdbcTemplate.execute("SET LOCAL app.current_tenant_id = '" + tenantId + "'");
            } catch (Exception e) {
                log.debug("Setting app.current_tenant_id skipped or deferred: {}", e.getMessage());
            }
        }
    }
}

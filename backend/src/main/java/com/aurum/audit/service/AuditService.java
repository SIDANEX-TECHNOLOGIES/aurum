package com.aurum.audit.service;

import com.aurum.audit.domain.AuditLog;
import com.aurum.audit.repo.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID tenantId, UUID actorId, String actorType, String action,
                       String entityType, String entityId, String beforeState,
                       String afterState, String ipAddress) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .tenantId(tenantId)
                    .actorId(actorId)
                    .actorType(actorType != null ? actorType : "SYSTEM")
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .beforeState(beforeState)
                    .afterState(afterState)
                    .ipAddress(ipAddress)
                    .build();
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Failed to persist audit log: action={}, entityType={}, entityId={}", action, entityType, entityId, e);
        }
    }
}

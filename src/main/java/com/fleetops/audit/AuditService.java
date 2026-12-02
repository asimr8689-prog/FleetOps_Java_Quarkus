package com.fleetops.audit;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * Records an immutable audit trail for every state-changing operation that
 * matters for compliance/troubleshooting (status changes, assignments,
 * financial entries, user/role changes).
 */
@ApplicationScoped
public class AuditService {

    @Inject
    AuditLogRepository repository;

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void record(Long organizationId, Long userId, String action, String entityType, Long entityId, String details) {
        AuditLog log = new AuditLog();
        log.organizationId = organizationId;
        log.userId = userId;
        log.action = action;
        log.entityType = entityType;
        log.entityId = entityId;
        log.details = details;
        repository.persist(log);
    }
}

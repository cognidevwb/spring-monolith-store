package com.acme.store.service;

import com.acme.store.model.AuditLog;
import com.acme.store.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cross-cutting: injected by ordering, payment, inventory and shipping,
 * which all append rows to the one shared audit_log table inside their
 * own business transactions. Every domain writes here; no domain owns
 * it. After decomposition this becomes an event stream each service
 * publishes to, not a table each service inserts into.
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository auditLogs;

    public AuditService(AuditLogRepository auditLogs) {
        this.auditLogs = auditLogs;
    }

    /** Joins the caller's transaction — an audit row commits or rolls back with the business write. */
    @Transactional
    public AuditLog record(String eventType, String entityType, Long entityId, String detail) {
        AuditLog entry = new AuditLog();
        entry.setEventType(eventType);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetail(detail);
        log.debug("audit {} {}#{}: {}", eventType, entityType, entityId, detail);
        return auditLogs.save(entry);
    }
}

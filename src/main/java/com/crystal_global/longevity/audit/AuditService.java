package com.crystal_global.longevity.audit;

import java.util.List;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.crystal_global.longevity.common.web.RequestLoggingFilter;

@Service
public class AuditService {

    private final AuditRepository auditRepository;

    public AuditService(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    /**
     * Joins the caller's transaction, so an action and its audit entry are saved together or not at all.
     *
     * @param actorId who did it; null for the system itself
     * @param action  what happened, e.g. "REPORT_VIEWED". Never put health data in here.
     */
    @Transactional
    public AuditEntry record(UUID actorId, String action, String entityType, String entityId) {
        return auditRepository.save(new AuditEntry(
                actorId, action, entityType, entityId, currentIp(), MDC.get(RequestLoggingFilter.REQUEST_ID)));
    }

    @Transactional(readOnly = true)
    public List<AuditEntry> history(String entityType, String entityId) {
        return auditRepository.findByEntityTypeAndEntityIdOrderByOccurredAtDesc(entityType, entityId);
    }

    /** null outside a request, e.g. in a scheduled job */
    private String currentIp() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest().getRemoteAddr()
                : null;
    }
}

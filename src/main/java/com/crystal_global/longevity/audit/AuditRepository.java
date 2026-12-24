package com.crystal_global.longevity.audit;

import java.util.List;
import java.util.UUID;

import org.springframework.data.repository.Repository;

/** Add and read only: the plain Repository type leaves out the delete methods. */
interface AuditRepository extends Repository<AuditEntry, UUID> {

    AuditEntry save(AuditEntry entry);

    List<AuditEntry> findByEntityTypeAndEntityIdOrderByOccurredAtDesc(String entityType, String entityId);
}

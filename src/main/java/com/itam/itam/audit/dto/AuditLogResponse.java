package com.itam.itam.audit.dto;

import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditActorType;
import com.itam.itam.audit.AuditLog;
import com.itam.itam.audit.AuditResourceType;
import java.time.Instant;
import java.util.UUID;

/** Public audit log row returned to administration screens. */
public record AuditLogResponse(
        UUID id, UUID tenantId, UUID userId, AuditActorType actorType, AuditAction action,
        AuditResourceType resourceType, UUID resourceId, String resourceName, String oldValues,
        String newValues, String ipAddress, String userAgent, Instant createdAt
) {

    public static AuditLogResponse from(final AuditLog auditLog) {
        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getTenantId(),
                auditLog.getUserId(),
                auditLog.getActorType(),
                auditLog.getAction(),
                auditLog.getResourceType(),
                auditLog.getResourceId(),
                auditLog.getResourceName(),
                auditLog.getOldValues(),
                auditLog.getNewValues(),
                auditLog.getIpAddress(),
                auditLog.getUserAgent(),
                auditLog.getCreatedAt()
        );
    }
}

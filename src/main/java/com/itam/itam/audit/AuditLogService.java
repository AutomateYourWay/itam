package com.itam.itam.audit;

import com.itam.itam.audit.dto.AuditLogResponse;
import java.util.List;
import java.util.UUID;

/** Service contract for recording and searching tenant audit history. */
public interface AuditLogService {

    List<AuditLogResponse> list(AuditLogFilter filter);

    List<AuditLogResponse> listForAsset(UUID assetId);

    void log(
            AuditAction action,
            AuditResourceType resourceType,
            UUID resourceId,
            String resourceName,
            Object oldValues,
            Object newValues
    );

    void logSystem(
            AuditAction action,
            AuditResourceType resourceType,
            UUID resourceId,
            String resourceName,
            Object oldValues,
            Object newValues
    );

    void logAgent(
            UUID tenantId,
            AuditAction action,
            AuditResourceType resourceType,
            UUID resourceId,
            String resourceName,
            Object oldValues,
            Object newValues
    );

    void logUser(
            UUID tenantId,
            UUID userId,
            AuditAction action,
            AuditResourceType resourceType,
            UUID resourceId,
            String resourceName,
            Object oldValues,
            Object newValues
    );
}

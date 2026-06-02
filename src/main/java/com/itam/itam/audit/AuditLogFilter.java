package com.itam.itam.audit;

import java.time.Instant;
import java.util.UUID;

/** Query filters accepted by the audit log list endpoint. */
public record AuditLogFilter(
        UUID userId, AuditResourceType resourceType, AuditAction action, UUID assetId,
        Instant startDate, Instant endDate
) {}

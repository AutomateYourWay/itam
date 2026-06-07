package com.itam.itam.dashboard;

import com.itam.itam.audit.dto.AuditLogResponse;
import java.util.List;
import java.util.Map;

/** Tenant-wide dashboard metrics. */
public record DashboardResponse(
        Map<String, Long> assets, Map<String, Long> agents, Map<String, Object> licenses,
        Map<String, Long> warranties, List<AuditLogResponse> recentActivity
) {}

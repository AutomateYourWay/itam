package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentPatchStatus;
import java.time.Instant;
import java.util.UUID;

/** Admin-facing OS patch posture response. */
public record PatchStatusResponse(
        UUID id, @JsonProperty("tenant_id") UUID tenantId, @JsonProperty("device_id") UUID deviceId,
        @JsonProperty("snapshot_id") UUID snapshotId, @JsonProperty("os_version") String osVersion,
        @JsonProperty("build_number") String buildNumber,
        @JsonProperty("security_patch_version") String securityPatchVersion,
        @JsonProperty("last_os_update_date") Instant lastOsUpdateDate,
        @JsonProperty("available_updates") Integer availableUpdates,
        @JsonProperty("available_updates_count") Integer availableUpdatesCount,
        @JsonProperty("compliance_status") String complianceStatus,
        @JsonProperty("patch_status") String patchStatus,
        @JsonProperty("last_updated") Instant lastUpdated
) {

    public static PatchStatusResponse from(AgentPatchStatus status) {
        return new PatchStatusResponse(
                status.getId(),
                status.getTenantId(),
                status.getDeviceId(),
                status.getSnapshotId(),
                status.getOsVersion(),
                status.getBuildNumber(),
                status.getSecurityPatchVersion(),
                status.getLastOsUpdateDate(),
                status.getAvailableUpdatesCount(),
                status.getAvailableUpdatesCount(),
                status.getComplianceStatus(),
                status.getComplianceStatus(),
                status.getLastUpdated()
        );
    }
}

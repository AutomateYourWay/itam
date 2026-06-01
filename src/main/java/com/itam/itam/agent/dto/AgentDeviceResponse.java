package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentDevice;
import java.time.Instant;
import java.util.UUID;

/** Admin-facing device summary for an enrolled endpoint agent. */
public record AgentDeviceResponse(
        UUID id, @JsonProperty("tenant_id") UUID tenantId, @JsonProperty("asset_id") UUID assetId,
        String hostname, @JsonProperty("os_name") String osName,
        @JsonProperty("os_version") String osVersion, String arch, String model,
        String manufacturer, @JsonProperty("serial_number") String serialNumber,
        @JsonProperty("agent_version") String agentVersion,
        @JsonProperty("health_status") String healthStatus,
        @JsonProperty("privacy_mode") String privacyMode,
        @JsonProperty("queued_events") Integer queuedEvents,
        @JsonProperty("enrolled_at") Instant enrolledAt,
        @JsonProperty("last_seen_at") Instant lastSeenAt,
        @JsonProperty("last_inventory_at") Instant lastInventoryAt,
        @JsonProperty("disk_encryption_status") String diskEncryptionStatus,
        @JsonProperty("firewall_status") String firewallStatus
) {

    public static AgentDeviceResponse from(AgentDevice device) {
        return new AgentDeviceResponse(
                device.getId(),
                device.getTenantId(),
                device.getAssetId(),
                device.getHostname(),
                device.getOsName(),
                device.getOsVersion(),
                device.getArch(),
                device.getModel(),
                device.getManufacturer(),
                device.getSerialNumber(),
                device.getAgentVersion(),
                device.getHealthStatus(),
                device.getPrivacyMode(),
                device.getQueuedEvents(),
                device.getEnrolledAt(),
                device.getLastSeenAt(),
                device.getLastInventoryAt(),
                device.getDiskEncryptionStatus(),
                device.getFirewallStatus()
        );
    }
}

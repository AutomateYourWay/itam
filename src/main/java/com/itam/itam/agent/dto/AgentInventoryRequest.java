package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Inventory snapshot uploaded by the endpoint agent. */
public record AgentInventoryRequest(
        @JsonProperty("tenant_id") UUID tenantId, InventoryAgent agent, InventoryDevice device,
        InventoryHardware hardware, List<InventoryNetworkInterface> network,
        List<InventorySoftware> software, List<InventoryUser> users,
        List<InventoryService> services, InventorySecurity security, PatchStatus patchStatus,
        @JsonProperty("collected_at") Instant collectedAt
) {

    public record InventoryAgent(String name, String version) {}

    public record InventoryDevice(
            @JsonProperty("device_id") UUID deviceId, String hostname, InventoryOs os, String arch,
            @JsonProperty("uptime_seconds") Long uptimeSeconds,
            @JsonProperty("current_user") String currentUser
    ) {}

    public record InventoryOs(String name, String version) {}

    public record InventoryHardware(
            String model, String manufacturer, @JsonProperty("serial_number") String serialNumber,
            @JsonProperty("cpu_brand") String cpuBrand,
            @JsonProperty("memory_bytes") Long memoryBytes, List<InventoryDisk> disks
    ) {}

    public record InventoryDisk(String name, @JsonProperty("size_bytes") Long sizeBytes) {}

    public record InventoryNetworkInterface(
            String name, @JsonProperty("mac_address") String macAddress,
            @JsonProperty("ip_addresses") List<String> ipAddresses
    ) {}

    public record InventorySoftware(
            String name, String version, String source,
            @JsonProperty("last_used_at") Instant lastUsedAt
    ) {}

    public record InventoryUser(String username, @JsonProperty("is_admin") boolean isAdmin) {}

    public record InventoryService(String name, String status) {}

    public record InventorySecurity(
            @JsonProperty("disk_encryption") PostureSignal diskEncryption, PostureSignal firewall,
            @JsonProperty("screen_lock") PostureSignal screenLock,
            @JsonProperty("os_updates") PostureSignal osUpdates,
            @JsonProperty("admin_user_count") Integer adminUserCount,
            @JsonProperty("risk_hints") List<String> riskHints
    ) {}

    public record PostureSignal(String status, String detail) {}

    public record PatchStatus(
            @JsonProperty("os_version") String osVersion,
            @JsonProperty("build_number") String buildNumber,
            @JsonProperty("security_patch_version") String securityPatchVersion,
            @JsonProperty("last_os_update_date") Instant lastOsUpdateDate,
            @JsonProperty("available_updates") Integer availableUpdates,
            @JsonProperty("available_updates_count") Integer availableUpdatesCount,
            @JsonProperty("last_updated") Instant lastUpdated
    ) {}
}

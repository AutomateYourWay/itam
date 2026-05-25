package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.InventorySnapshot;
import java.time.Instant;
import java.util.UUID;

/** Admin-facing latest inventory snapshot response. */
public record InventorySnapshotResponse(
        UUID id, @JsonProperty("tenant_id") UUID tenantId, @JsonProperty("device_id") UUID deviceId,
        @JsonProperty("agent_name") String agentName,
        @JsonProperty("agent_version") String agentVersion,
        @JsonProperty("privacy_mode") String privacyMode, @JsonProperty("raw_json") String rawJson,
        @JsonProperty("collected_at") Instant collectedAt
) {

    public static InventorySnapshotResponse from(InventorySnapshot snapshot) {
        return new InventorySnapshotResponse(
                snapshot.getId(),
                snapshot.getTenantId(),
                snapshot.getDeviceId(),
                snapshot.getAgentName(),
                snapshot.getAgentVersion(),
                snapshot.getPrivacyMode(),
                snapshot.getRawJson(),
                snapshot.getCollectedAt()
        );
    }
}

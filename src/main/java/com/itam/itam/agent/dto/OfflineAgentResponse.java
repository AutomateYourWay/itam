package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentDevice;
import java.time.Instant;
import java.util.UUID;

/** Connectivity classification for an enrolled endpoint. */
public record OfflineAgentResponse(
        UUID id, @JsonProperty("device_id") UUID deviceId,
        @JsonProperty("agent_device_id") UUID agentDeviceId, String hostname,
        @JsonProperty("last_seen_at") Instant lastSeenAt,
        @JsonProperty("connectivity_status") String connectivityStatus,
        @JsonProperty("offline_status") String offlineStatus,
        @JsonProperty("days_offline") Long daysOffline
) {

    public static OfflineAgentResponse from(
            final AgentDevice device,
            final String status,
            final long daysOffline
    ) {
        return new OfflineAgentResponse(
                device.getId(),
                device.getId(),
                device.getId(),
                device.getHostname(),
                device.getLastSeenAt(),
                status,
                status,
                daysOffline
        );
    }
}

package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.UUID;

/** Health signal uploaded by an endpoint agent. */
public record AgentHeartbeatRequest(
        @JsonProperty("tenant_id") UUID tenantId, @JsonProperty("device_id") UUID deviceId,
        @JsonProperty("agent_version") String agentVersion, @NotBlank String status,
        @JsonProperty("privacy_mode") String privacyMode,
        @JsonProperty("queued_events") Integer queuedEvents,
        @JsonProperty("collected_at") Instant collectedAt
) {}

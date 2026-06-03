package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentLogEntry;
import java.time.Instant;
import java.util.UUID;

/** Operational log event shown to administrators. */
public record AgentLogEntryResponse(
        UUID id, @JsonProperty("device_id") UUID deviceId, String level, String message,
        String context, @JsonProperty("occurred_at") Instant occurredAt,
        @JsonProperty("created_at") Instant createdAt
) {

    public static AgentLogEntryResponse from(AgentLogEntry entry) {
        return new AgentLogEntryResponse(
                entry.getId(),
                entry.getDeviceId(),
                entry.getLevel(),
                entry.getMessage(),
                entry.getContext(),
                entry.getOccurredAt(),
                entry.getCreatedAt()
        );
    }
}

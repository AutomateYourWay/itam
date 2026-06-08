package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentAuditEvent;
import java.time.Instant;
import java.util.UUID;

public record EnrollmentEventResponse(
        UUID id, @JsonProperty("device_id") UUID deviceId,
        @JsonProperty("event_type") String eventType, String message,
        @JsonProperty("created_at") Instant createdAt
) {

    public static EnrollmentEventResponse from(final AgentAuditEvent event) {
        return new EnrollmentEventResponse(
                event.getId(),
                event.getDeviceId(),
                event.getEventType(),
                event.getDetailJson(),
                event.getCreatedAt()
        );
    }
}

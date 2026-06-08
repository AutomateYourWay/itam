package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentAuditEvent;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record DeviceTimelineItemResponse(
        UUID id, Instant timestamp, @JsonProperty("event_type") String eventType, String source,
        @JsonProperty("actor_type") String actorType, @JsonProperty("actor_name") String actorName,
        @JsonProperty("resource_type") String resourceType,
        @JsonProperty("resource_id") UUID resourceId, String title, String summary,
        Map<String, Object> details
) {

    public static DeviceTimelineItemResponse from(final AgentAuditEvent event) {
        return new DeviceTimelineItemResponse(
                event.getId(),
                event.getCreatedAt(),
                event.getEventType(),
                "agent",
                event.getActorUserId() == null ? "system" : "user",
                event.getActorUserId() == null ? "System" : event.getActorUserId().toString(),
                "agent_device",
                event.getDeviceId(),
                title(event.getEventType()),
                event.getDetailJson(),
                Map.of()
        );
    }

    private static String title(final String eventType) {
        if (eventType == null || eventType.isBlank()) {
            return "Device event";
        }
        return eventType.replace('.', ' ');
    }
}

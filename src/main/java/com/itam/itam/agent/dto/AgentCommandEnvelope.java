package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentCommand;
import com.itam.itam.agent.AgentCommandStatus;
import java.time.Instant;
import java.util.UUID;

/** Command envelope returned to agents and admins. */
public record AgentCommandEnvelope(
        UUID id, CommandPayloadDto command, AgentCommandStatus status,
        @JsonProperty("delivered_at") Instant deliveredAt,
        @JsonProperty("completed_at") Instant completedAt,
        @JsonProperty("created_at") Instant createdAt, AgentCommandResultDto result
) {

    public static AgentCommandEnvelope from(
            AgentCommand command,
            CommandPayloadDto payload,
            AgentCommandResultDto result
    ) {
        return new AgentCommandEnvelope(
                command.getId(),
                payload,
                command.getStatus(),
                command.getDeliveredAt(),
                command.getCompletedAt(),
                command.getCreatedAt(),
                result
        );
    }
}

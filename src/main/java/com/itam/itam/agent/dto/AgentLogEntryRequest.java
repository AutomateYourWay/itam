package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Log event uploaded by the endpoint agent. */
public record AgentLogEntryRequest(
        @NotBlank @Size(max = 20) String level, @NotBlank @Size(max = 4000) String message,
        @Size(max = 8000) String context, @JsonProperty("occurred_at") @NotNull Instant occurredAt
) {}

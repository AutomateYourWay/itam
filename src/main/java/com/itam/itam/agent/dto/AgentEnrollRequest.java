package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

/** Enrollment payload sent by the Rust endpoint agent. */
public record AgentEnrollRequest(
        @JsonProperty("tenant_id") UUID tenantId,
        @JsonProperty("enrollment_token") @NotBlank String enrollmentToken, String endpoint,
        @JsonProperty("agent_version") String agentVersion
) {}

package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

/**
 * Enrollment response containing persistent device identity and agent bearer
 * token.
 */
public record AgentEnrollResponse(
        @JsonProperty("device_id") UUID deviceId, @JsonProperty("agent_token") String agentToken,
        @JsonProperty("tenant_id") UUID tenantId, AgentPolicyDto policy
) {}

package com.itam.itam.agent.dto;

import java.util.List;

/** Pending command poll response expected by the endpoint agent. */
public record AgentCommandsResponse(List<AgentCommandEnvelope> commands) {}

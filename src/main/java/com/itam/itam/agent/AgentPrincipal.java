package com.itam.itam.agent;

import java.util.UUID;

/** Authenticated endpoint-agent identity established from its bearer token. */
public record AgentPrincipal(UUID tenantId, UUID deviceId, UUID tokenId) {}

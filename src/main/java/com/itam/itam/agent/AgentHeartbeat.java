package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Historical heartbeat event from an endpoint agent. */
@Entity
@Table(name = "agent_heartbeats")
public class AgentHeartbeat extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    private String agentVersion;

    private String healthStatus;

    private String privacyMode;

    private Integer queuedEvents;

    @Column(nullable = false)
    private Instant collectedAt;

    protected AgentHeartbeat() {
    }

    public AgentHeartbeat(
            UUID tenantId,
            UUID deviceId,
            String agentVersion,
            String healthStatus,
            String privacyMode,
            Integer queuedEvents,
            Instant collectedAt
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.agentVersion = agentVersion;
        this.healthStatus = healthStatus;
        this.privacyMode = privacyMode;
        this.queuedEvents = queuedEvents;
        this.collectedAt = collectedAt;
    }
}

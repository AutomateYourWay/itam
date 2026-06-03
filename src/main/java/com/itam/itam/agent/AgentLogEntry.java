package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Operational log event uploaded by an endpoint agent. */
@Entity
@Table(name = "agent_logs")
public class AgentLogEntry extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private String level;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(columnDefinition = "TEXT")
    private String context;

    @Column(nullable = false)
    private Instant occurredAt;

    protected AgentLogEntry() {
    }

    public AgentLogEntry(
            UUID tenantId,
            UUID deviceId,
            String level,
            String message,
            String context,
            Instant occurredAt
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.level = level;
        this.message = message;
        this.context = context;
        this.occurredAt = occurredAt;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public String getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public String getContext() {
        return context;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}

package com.itam.itam.agent;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import java.util.UUID;

/** Lightweight audit event for agent administration and command activity. */
@Entity
@Table(name = "agent_audit_events")
public class AgentAuditEvent extends AgentTenantEntity {

    private UUID deviceId;

    private UUID actorUserId;

    private String eventType;

    @Column(columnDefinition = "TEXT")
    private String detailJson;

    protected AgentAuditEvent() {
    }

    public AgentAuditEvent(
            UUID tenantId,
            UUID deviceId,
            UUID actorUserId,
            String eventType,
            String detailJson
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.actorUserId = actorUserId;
        this.eventType = eventType;
        this.detailJson = detailJson;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public UUID getActorUserId() {
        return actorUserId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getDetailJson() {
        return detailJson;
    }
}

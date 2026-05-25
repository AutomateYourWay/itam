package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Command queued by an admin for an endpoint agent. */
@Entity
@Table(name = "agent_commands")
public class AgentCommand extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AgentCommandType type;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AgentCommandStatus status;

    private UUID createdBy;

    private Instant deliveredAt;

    private Instant completedAt;

    protected AgentCommand() {
    }

    public AgentCommand(
            UUID tenantId,
            UUID deviceId,
            AgentCommandType type,
            String payloadJson,
            UUID createdBy
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.type = type;
        this.payloadJson = payloadJson;
        this.createdBy = createdBy;
        this.status = AgentCommandStatus.PENDING;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public AgentCommandType getType() {
        return type;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public AgentCommandStatus getStatus() {
        return status;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void markDelivered(Instant now) {
        if (status == AgentCommandStatus.PENDING) {
            status = AgentCommandStatus.DELIVERED;
            deliveredAt = now;
        }
    }

    public void markFinished(boolean success, Instant now) {
        status = success ? AgentCommandStatus.COMPLETED : AgentCommandStatus.FAILED;
        completedAt = now;
    }
}

package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Latest service state discovered on an endpoint. */
@Entity
@Table(name = "agent_services")
public class AgentServiceRecord extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private UUID snapshotId;

    private String name;

    private String status;

    protected AgentServiceRecord() {
    }

    public AgentServiceRecord(
            UUID tenantId,
            UUID deviceId,
            UUID snapshotId,
            String name,
            String status
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.snapshotId = snapshotId;
        this.name = name;
        this.status = status;
    }
}

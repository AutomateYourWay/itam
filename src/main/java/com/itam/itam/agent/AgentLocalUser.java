package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Latest local user discovered on an endpoint. */
@Entity
@Table(name = "agent_local_users")
public class AgentLocalUser extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private UUID snapshotId;

    private String username;

    @Column(nullable = false)
    private boolean isAdmin;

    protected AgentLocalUser() {
    }

    public AgentLocalUser(
            UUID tenantId,
            UUID deviceId,
            UUID snapshotId,
            String username,
            boolean isAdmin
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.snapshotId = snapshotId;
        this.username = username;
        this.isAdmin = isAdmin;
    }
}

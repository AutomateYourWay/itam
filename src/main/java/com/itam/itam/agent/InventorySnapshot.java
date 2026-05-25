package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Raw inventory document uploaded by an endpoint agent. */
@Entity
@Table(name = "inventory_snapshots")
public class InventorySnapshot extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    private String agentName;

    private String agentVersion;

    private String privacyMode;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawJson;

    @Column(nullable = false)
    private Instant collectedAt;

    protected InventorySnapshot() {
    }

    public InventorySnapshot(
            UUID tenantId,
            UUID deviceId,
            String agentName,
            String agentVersion,
            String privacyMode,
            String rawJson,
            Instant collectedAt
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.agentName = agentName;
        this.agentVersion = agentVersion;
        this.privacyMode = privacyMode;
        this.rawJson = rawJson;
        this.collectedAt = collectedAt;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public String getAgentName() {
        return agentName;
    }

    public String getAgentVersion() {
        return agentVersion;
    }

    public String getPrivacyMode() {
        return privacyMode;
    }

    public String getRawJson() {
        return rawJson;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }
}

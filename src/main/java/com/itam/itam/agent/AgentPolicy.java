package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Tenant default or device-specific effective-agent policy settings. */
@Entity
@Table(name = "agent_policies")
public class AgentPolicy extends AgentTenantEntity {

    private UUID deviceId;

    @Column(nullable = false)
    private int heartbeatIntervalSeconds;

    @Column(nullable = false)
    private int inventoryIntervalSeconds;

    @Column(nullable = false)
    private boolean allowScripts;

    @Column(nullable = false)
    private int scriptTimeoutSeconds;

    @Column(nullable = false)
    private int maxCommandOutputBytes;

    @Column(nullable = false)
    private String enabledCollectors;

    private String privacyModeOverride;

    protected AgentPolicy() {
    }

    public AgentPolicy(UUID tenantId, UUID deviceId, AgentPolicyDefaults defaults) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        update(defaults.toDto());
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public int getHeartbeatIntervalSeconds() {
        return heartbeatIntervalSeconds;
    }

    public int getInventoryIntervalSeconds() {
        return inventoryIntervalSeconds;
    }

    public boolean isAllowScripts() {
        return allowScripts;
    }

    public int getScriptTimeoutSeconds() {
        return scriptTimeoutSeconds;
    }

    public int getMaxCommandOutputBytes() {
        return maxCommandOutputBytes;
    }

    public String getEnabledCollectors() {
        return enabledCollectors;
    }

    public String getPrivacyModeOverride() {
        return privacyModeOverride;
    }

    public void update(com.itam.itam.agent.dto.AgentPolicyDto request) {
        this.heartbeatIntervalSeconds = request.heartbeatIntervalSeconds();
        this.inventoryIntervalSeconds = request.inventoryIntervalSeconds();
        this.allowScripts = request.allowScripts();
        this.scriptTimeoutSeconds = request.scriptTimeoutSeconds();
        this.maxCommandOutputBytes = request.maxCommandOutputBytes();
        this.enabledCollectors = String.join(",", request.enabledCollectors());
        this.privacyModeOverride = request.privacyModeOverride();
    }
}

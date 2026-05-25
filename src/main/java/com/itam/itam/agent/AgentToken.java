package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Bearer credential issued to an enrolled endpoint agent. */
@Entity
@Table(name = "agent_tokens")
public class AgentToken extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false, unique = true)
    private String tokenHash;

    private Instant lastUsedAt;

    private Instant revokedAt;

    protected AgentToken() {
    }

    public AgentToken(UUID tenantId, UUID deviceId, String tokenHash) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.tokenHash = tokenHash;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getLastUsedAt() {
        return lastUsedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public boolean isActiveFor(UUID deviceId) {
        return revokedAt == null && this.deviceId.equals(deviceId);
    }

    public void markUsed(Instant now) {
        lastUsedAt = now;
    }
}

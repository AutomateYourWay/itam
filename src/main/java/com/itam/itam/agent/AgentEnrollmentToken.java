package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Short-lived one-time or limited-use token used to enroll endpoint agents. */
@Entity
@Table(name = "agent_enrollment_tokens")
public class AgentEnrollmentToken extends AgentTenantEntity {

    @Column(nullable = false, unique = true)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int maxUses;

    @Column(nullable = false)
    private int usedCount;

    private String labels;

    private UUID createdBy;

    private Instant revokedAt;

    protected AgentEnrollmentToken() {
    }

    public AgentEnrollmentToken(
            UUID tenantId,
            String tokenHash,
            Instant expiresAt,
            int maxUses,
            String labels,
            UUID createdBy
    ) {
        assignTenant(tenantId);
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.maxUses = maxUses;
        this.labels = labels;
        this.createdBy = createdBy;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public int getMaxUses() {
        return maxUses;
    }

    public int getUsedCount() {
        return usedCount;
    }

    public String getLabels() {
        return labels;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public boolean canUse(UUID tenantId, Instant now) {
        return getTenantId().equals(tenantId) && revokedAt == null && expiresAt.isAfter(now)
                && usedCount < maxUses;
    }

    public void markUsed() {
        usedCount++;
    }

    public void revoke(final Instant revokedAt) {
        this.revokedAt = revokedAt;
    }
}
